"""Read the local Minecraft 1.20.1 status and publish only aggregate counts."""
import json,os,socket,struct,time
from pathlib import Path
from tempfile import NamedTemporaryFile

PORT=25567
DEST=Path("/opt/example/state/forge.json")

def varint(n):
    encoded=bytearray()
    while n>127:
        encoded.append((n&127)|128)
        n>>=7
    encoded.append(n)
    return bytes(encoded)

def number(stream):
    n=0
    for i in range(5):
        val=stream.read(1)
        if not val: raise EOFError()
        n|=(val[0]&127)<<(7*i)
        if val[0]<128: return n
    raise ValueError("Invalid packet size")

def status(port=PORT):
    with socket.create_connection(("127.0.0.1",port),timeout=2) as sock:
        host=b'localhost'
        handshake=b'\0'+varint(763)+varint(len(host))+host+struct.pack('>H',port)+b'\1'
        sock.sendall(varint(len(handshake))+handshake+b'\1\0')
        with sock.makefile('rb') as stream:
            size=number(stream)
            if not 2<=size<=2097152 or number(stream)!=0: raise ValueError("Invalid response")
            length=number(stream)
            if length>size: raise ValueError("Invalid data")
            data=json.loads(stream.read(length))
    counts=data['players']
    online,capacity=counts['online'],counts['max']
    if not all(type(v) is int and v>=0 for v in (online,capacity)): raise ValueError("Invalid count")
    return dict(online=online,capacity=capacity,available=True)

if __name__=="__main__":
    while True:
        try:
            snapshot=status()
        except (OSError,ValueError,TypeError,KeyError,EOFError):
            snapshot=dict(online=0,capacity=0,available=False)
        with NamedTemporaryFile(dir=DEST.parent,mode='w',delete=False) as tmp:
            json.dump(dict(snapshot,checked=int(time.time()*1000)),tmp)
            os.chmod(tmp.name,0o644)
        os.replace(tmp.name,DEST)
        time.sleep(8)
