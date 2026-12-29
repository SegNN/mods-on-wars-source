"""Private QA. Resolve exact names and silence only the local test profile."""
from pathlib import Path
import re, shutil
from bundle import check
from originals import path

def stage(src, dst):
    src, dst=Path(src),Path(dst)
    dst.parent.mkdir(exist_ok=True,parents=True)
    if not dst.exists() or src.read_bytes()!=dst.read_bytes():
        check(dst)
        shutil.copyfile(src,dst)

def mute(root):
    opts=Path(root)/"options.txt"
    opts.parent.mkdir(exist_ok=True,parents=True)
    text=opts.read_text('utf-8') if opts.exists() else ''
    for key,value in [('soundCategory_master','0.0'),('lang','ru_ru'),('tutorialStep','none'),('onboardAccessibility','false')]:
        text=''.join(row+'\n' for row in text.splitlines() if not row.startswith(key+':'))
        text+=key+':'+value+'\n'
    check(opts)
    opts.write_text(text,'utf-8')

if __name__=="__main__":
    gradle=Path("build.gradle").read_text('utf-8')
    for key in ['medical','vehicle']:
        version=re.search('preview:'+key+':([.0-9]+)',gradle)[1]
        stage('runtime/'+key+'.jar','runtime/'+key+'-'+version+'.jar')
    stage('runtime/fleet.jar','run/mods/official.jar')
    stage(path("Q.M.P 1.20.1"),'run/mods/qmp.jar')
    mute('run')
    for key in ['medical','vehicle','guns','effects','gecko','snassets']:
        src=path('snassets') if key=='snassets' else path('geckolib-forge') if key=='gecko' else 'runtime/'+key+'.jar'
        stage(src,'check/runtime/'+key+'-'+version+'.jar')
    stage('runtime/fleet.jar','check/run/mods/official.jar')
    stage(path('Q.M.P 1.20.1'),'check/run/mods/qmp.jar')
    mute('check/run')
