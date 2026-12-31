"""Prepare Forge and the signed Example pack. The Rust parent owns the Java process."""
from pathlib import Path
import hashlib, json, sys, uuid
from minecraft_launcher_lib import forge, command, runtime

# Bound individual requests during first installation, including stalled CDN connections.
import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry
_original_init=requests.Session.__init__
def init_http(self):
    _original_init(self)
    self.mount("https://", HTTPAdapter(max_retries=Retry(total=2,backoff_factor=1,status_forcelist=(429,502,503,504))))
requests.Session.__init__=init_http
_original_request=requests.Session.request
def request(self,*args,**kwargs):
    kwargs.setdefault("timeout",(12,35))
    return _original_request(self,*args,**kwargs)
requests.Session.request=request
VERSION="1.20.1-47.4.28"
JVM="java-runtime-gamma"

def report(message):
    print(message,file=sys.stderr,flush=True)

def setup(base):
    installed=forge.forge_to_installed_version(VERSION)
    marker=base/("installed-"+VERSION)
    java=runtime.get_executable_path(JVM,str(base))
    cb={"setStatus":report}
    if not java or not Path(java).is_file():
        runtime.install_jvm_runtime(JVM,str(base),callback=cb)
        java=runtime.get_executable_path(JVM,str(base))
    if not java:
        raise RuntimeError("Java 17 installation failed")
    if not marker.exists() or not (base/'versions'/installed/(installed+'.json')).is_file():
        forge.install_forge_version(VERSION,str(base),callback=cb,java=java)
        if not (base/'libraries/net/minecraftforge/forge'/VERSION/('forge-'+VERSION+'-client.jar')).is_file():
            raise RuntimeError('Forge client missing after installation')
        marker.write_text(VERSION)
    return installed,java

def main():
    root=Path(sys.argv[1]).resolve()
    name=sys.argv[2]
    base=root/'runtime'
    game=root/'game'
    base.mkdir(exist_ok=True)
    game.mkdir(exist_ok=True)
    installed,java=setup(base)
    ident=uuid.UUID(bytes=hashlib.md5(('OfflinePlayer:'+name).encode()).digest(),version=3)
    opts=dict(username=name,uuid=str(ident),token='',executablePath=str(java),gameDirectory=str(game),launcherName='Example',launcherVersion='1.0',jvmArguments=['-Xmx'+str(int(sys.argv[3]))+'M','-Dfile.encoding=UTF-8'])
    args=command.get_minecraft_command(installed,str(base),opts)
    if sys.platform=="darwin" and "-XstartOnFirstThread" not in args:
        args.insert(1,"-XstartOnFirstThread")
    # Example profiles have no Xbox or Microsoft session.
    for flag in ("--clientId","--xuid","--userType"):
        if flag in args:
            i=args.index(flag)
            del args[i:i+2]
    (root/'java.json').write_text(json.dumps(args[0]),encoding='ascii')
    with (root/'launch.args').open('w',encoding='mbcs' if sys.platform=='win32' else 'utf-8') as f:
        for a in args[1:]:
            print(json.dumps(a,ensure_ascii=False),file=f)

if __name__=='__main__':main()
