import random,subprocess
from midiutil import MIDIFile
random.seed(7)
def ecrire(nom,bpm,progs,jouer,mesures):
    m=MIDIFile(16,file_format=1);
    for i in range(16): m.addTempo(i,0,bpm)
    for ch,p,vol,pan in progs: m.addProgramChange(ch,ch,0,p);m.addControllerEvent(ch,ch,0,7,vol);m.addControllerEvent(ch,ch,0,10,pan);m.addControllerEvent(ch,ch,0,91,55)
    ev=[];jouer(lambda ch,k,t,d,v:ev.append((ch,k,t,d,v)));
    for r in range(3):
        for ch,k,t,d,v in ev: m.addNote(ch,ch,k,max(0,t+r*mesures*4),d,v)
    m.writeFile(open(nom+'.mid','wb'))
    subprocess.run(['fluidsynth','-ni','-g','0.7','-r','44100','-F',nom+'.wav','/usr/share/sounds/sf2/FluidR3_GM.sf2',nom+'.mid'],check=True,capture_output=True)
    L=mesures*4*60/bpm
    subprocess.run(['ffmpeg','-y','-loglevel','error','-ss',str(L),'-t',str(L+.5),'-i',nom+'.wav','-af','loudnorm=I=-18:TP=-2','-ar','44100','-b:a','112k',nom+'.mp3'],check=True);print(nom,L)
h=lambda:random.randint(-5,5)
# calme : bossa, piano électrique, contrebasse, guitare nylon, vibraphone
A=[([50,57],[65,69,72,76]),([43,50],[65,69,71,76]),([48,55],[64,67,71,74]),([45,52],[64,67,70,73]),([50,57],[65,69,72,76]),([43,50],[65,68,71,76]),([48,55],[64,67,71,74]),([48,55],[64,67,69,74])]
B=[([53,48],[64,69,72,76]),([46,53],[62,65,69,74]),([52,47],[62,67,71,74]),([45,52],[61,67,70,76]),([50,57],[65,69,72,76]),([43,50],[65,69,71,76]),([48,55],[64,67,71,74]),([45,52],[61,67,70,76])]
def calme(n):
    mel=[(0,.5,81),(.5,.5,79),(1.5,1.5,76),(4,.5,77),(4.5,1,76),(6,1.5,74),(8,.5,76),(9,.5,79),(9.5,2,83),(12.5,.5,81),(13,.5,79),(13.5,2,76),(16,.5,81),(16.5,.5,84),(17.5,1.5,81),(20,.5,80),(20.5,1,77),(22,1.5,74),(24.5,3,79),
         (32,1,84),(33.5,.5,81),(34,1.5,79),(36,.5,81),(37,2,77),(40,1,79),(41.5,.5,78),(42,1.5,74),(44.5,.5,76),(45,.5,79),(45.5,2,82),(48,.5,81),(49,.5,77),(49.5,2,76),(52,.5,74),(52.5,.5,77),(53.5,2,81),(56,3,79),(60.5,.5,76),(61,.5,79),(61.5,2,76)]
    for i,(ba,ac) in enumerate(A+B):
        t=i*4;n(1,ba[0]-12 if ba[0]>47 else ba[0],t,1.4,92+h());n(1,ba[1]-12,t+1.5,.45,78+h());n(1,ba[1]-12,t+2,1.4,88+h());n(1,ba[0]-12 if ba[0]>47 else ba[0],t+3.5,.45,76+h())
        for x,d in [(0,.9),(1.5,.4),(2.5,.9)] if i%2==0 else [(.5,.8),(2,.4),(3,.8)]:
            for k in ac: n(0,k,t+x+random.random()*.02,d,62+h())
        for j,x in enumerate([0,.5,1,1.5,2,2.5,3,3.5]): n(2,([ba[0]]+ac)[[0,2,1,3,4,2,3,1][j]],t+x,.45,46+h())
        for x in range(8): n(9,42,t+x*.5,.2,44+(10 if x%2 else 0)+h())
        for x in [0,1.5,2,3.5]: n(9,36,t+x,.2,52+h())
        for x in ([0,1.5,3] if i%2==0 else [1,2.5]): n(9,37,t+x,.2,58+h())
    for t,d,k in mel: n(3,k,t+random.random()*.02,d*1.3,74+h())
ecrire('fond-calme',116,[(0,4,84,50),(1,32,112,64),(2,24,78,90),(3,11,84,74),(9,40,96,64)],calme,16)
# jeu : suspense léger, pizzicati, marimba, basse, cordes
P=[(45,[57,60,64]),(45,[57,60,65]),(41,[57,60,65]),(40,[56,59,64]),(45,[57,60,64]),(38,[57,62,65]),(41,[57,60,65]),(40,[56,59,62]),(45,[57,60,64]),(43,[55,59,62]),(41,[57,60,65]),(40,[56,59,64]),(38,[57,62,65]),(45,[57,60,64]),(47,[53,57,62]),(40,[56,59,62])]
def jeu(n):
    for i,(ba,ac) in enumerate(P):
        t=i*4
        for x in range(8): n(1,ba-12+(12 if x in(3,6) else 0),t+x*.5,.35,(92 if x%4==0 else 74)+h())
        for j,x in enumerate([0,.5,1,1.5,2,2.5,3,3.5]): n(0,([*ac,ac[0]+12])[[0,1,2,3,2,1,2,1][j]]+12,t+x,.3,(86 if j%4==0 else 66)+h())
        if i%2: 
            for x,k in [(0,ac[2]+12),(.75,ac[1]+12),(1.5,ac[2]+12),(2.5,ac[0]+24)]: n(3,k,t+x,.4,78+h())
        for k in ac: n(2,k,t,3.9,50)
        for x in range(16): n(9,70,t+x*.25,.1,(60 if x%4==2 else 36)+h())
        for x in (0,2): n(9,36,t+x,.2,82+h())
        for x in (1,3): n(9,37,t+x,.2,66+h())
        if i%8==7: 
            for x in range(4): n(9,[45,45,43,41][x],t+3+x*.25,.2,70+x*6)
ecrire('fond-jeu',124,[(0,45,108,44),(1,33,100,64),(2,48,58,64),(3,12,92,88),(9,0,92,64)],jeu,16)
