import subprocess
from midiutil import MIDIFile
m=MIDIFile(16,file_format=1);m.addTempo(0,0,132)
for ch,p,v in [(0,56,112),(1,60,96),(2,57,100),(3,48,90),(4,47,120)]: m.addProgramChange(ch,ch,0,p);m.addControllerEvent(ch,ch,0,7,v);m.addControllerEvent(ch,ch,0,91,80)
def ac(t,d,N,v=104):
    for ch,k in N: m.addNote(ch,ch,k,t,d,v)
for t,d in [(0,.3),(.33,.3),(.66,.3)]: ac(t,d,[(0,67),(2,55),(1,60)],96)
ac(1,1.4,[(0,72),(1,64),(1,67),(2,60),(2,48),(3,64),(3,67),(4,36)],112);ac(2.5,.45,[(0,67),(1,64),(2,55)]);ac(3,.45,[(0,72),(1,64),(2,60)]);ac(3.5,.45,[(0,74),(1,65),(2,62)])
ac(4,4,[(0,76),(0,79),(1,67),(1,72),(2,60),(2,48),(3,64),(3,67),(3,72),(3,76),(4,36)],120)
m.addNote(9,9,49,1,1,100);m.addNote(9,9,49,4,4,118)
m.writeFile(open('f.mid','wb'));subprocess.run(['fluidsynth','-ni','-g','0.7','-r','44100','-F','f.wav','/usr/share/sounds/sf2/FluidR3_GM.sf2','f.mid'],check=True,capture_output=True)
subprocess.run('ffmpeg -y -loglevel error -t 5 -i f.wav -af "afade=t=out:st=3.6:d=1.3,loudnorm=I=-15:TP=-1.5" -ar 44100 -b:a 112k fanfare.mp3',shell=True,check=True)
