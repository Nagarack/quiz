# Six boucles originales de 16 mesures, instruments échantillonnés FluidR3
import random,subprocess
from midiutil import MIDIFile
random.seed(11);h=lambda n=5:random.randint(-n,n)
K,S,HH,HO,RIM,CL,CR,SH,CB,CH,CLo=36,38,42,46,37,39,49,70,56,63,64
def ecrire(nom,bpm,progs,jouer,sw=0):
    m=MIDIFile(16,file_format=1);[m.addTempo(i,0,bpm) for i in range(16)]
    for ch,p,v,pan in progs:m.addProgramChange(ch,ch,0,p);m.addControllerEvent(ch,ch,0,7,v);m.addControllerEvent(ch,ch,0,10,pan);m.addControllerEvent(ch,ch,0,91,40)
    ev=[];jouer(lambda ch,k,t,d,v:ev.append((ch,k,t,d,max(1,min(127,v+h())))))
    G={}
    for r in range(3):
        for ch,k,t,d,v in ev:G.setdefault((ch,k),{})[round(t+(sw if abs(t%1-.5)<.01 else 0)+r*64,3)]=(d,v)
    for (ch,k),N in G.items():
        T=sorted(N)
        for i,t in enumerate(T):
            d,v=N[t];d=min(d,T[i+1]-t-.02) if i+1<len(T) else d
            if d>0:m.addNote(ch,ch,k,t,d,v)
    m.writeFile(open(nom+'.mid','wb'));subprocess.run(['fluidsynth','-ni','-g','0.7','-r','44100','-F',nom+'.wav','/usr/share/sounds/sf2/FluidR3_GM.sf2',nom+'.mid'],check=True,capture_output=True)
    L=64*60/bpm;subprocess.run(['ffmpeg','-y','-loglevel','error','-ss',str(L),'-t',str(L+.5),'-i',nom+'.wav','-af','loudnorm=I=-18:TP=-2','-ac','1','-ar','44100','-b:a','88k',nom+'.mp3'],check=True);print(nom,bpm)
def bat(n,t,k=(),s=(),hh=(),ho=(),x=()):
    for a in k:n(9,K,t+a,.2,104)
    for a in s:n(9,S,t+a,.2,96)
    for i,a in enumerate(hh):n(9,HH,t+a,.1,74 if a%1==0 else 54)
    for a in ho:n(9,HO,t+a,.2,70)
    for p,a,v in x:n(9,p,t+a,.2,v)
H8=[i/2 for i in range(8)];H16=[i/4 for i in range(16)]
def ligne(n,ch,notes,v,d=1):
    for t,l,k in notes:n(ch,k,t,l*d,v)
# --- pendant les questions
def funk(n):  # basse slap, clavinet, cuivres, en mi mineur
    R=[40,40,45,47]*4
    for b in range(16):
        t=b*4;r=R[b]
        for a,o,v in[(0,0,110),(.75,0,84),(1.5,12,100),(2,0,96),(2.5,10,88),(3,12,96),(3.5,7,84)]:n(1,r-12+o,t+a,.22,v)
        A={40:[64,67,71,74],45:[64,67,69,73],47:[63,66,69,75]}[r]
        for a in(.5,1.25,1.75,2.75,3.25):
            for k in A:n(0,k,t+a,.12,82)
        bat(n,t,(0,1.75,2.5),(1,3),H16,(3.5,) if b%2 else ())
        if b%4==3:
            for a,l in((1.5,.2),(2,.2),(2.75,.9)):
                for k in A[:3]:n(2,k+12-(12 if k>70 else 0),t+a,l,98)
        if b>=8:ligne(n,3,[(t,.4,76),(t+.75,.2,74),(t+1.5,.4,71),(t+2.5,.2,74),(t+3,.6,76 if b%2 else 79)],80)
        if b%8==7:
            for i in range(4):n(9,[S,48,45,41][i],t+3+i/4,.2,90+i*6)
ecrire('jeu-1',112,[(0,7,86,44),(1,36,110,64),(2,61,96,78),(3,16,58,56),(9,0,100,64)],funk)
def espion(n): # suspense jazz, walking et vibraphone
    C=[(38,[62,65,69,72]),(38,[62,65,69,72]),(43,[62,65,70,74]),(45,[61,64,67,70])]*4
    for b,(r,A) in enumerate(C):
        t=b*4;w=[r,r+3,r+5,r+6] if b%2==0 else [r,r+7,r+5,r+1]
        for i,k in enumerate(w):n(1,k,t+i,.85,104)
        for a in(.5,2.5) if b%2 else (1.5,3.5):
            for k in A:n(0,k,t+a,.2,70)
        bat(n,t,(0,),(),(),(),[(51,x,78 if x%2 else 62) for x in(0,1,1.5,2,3,3.5)]+[(RIM,1,64),(RIM,3,64),(44,1,60),(44,3,60)])
        P=[[(0,.4,74),(.5,.4,77),(1.5,.9,81),(3,.4,80)],[(0,1.4,81),(2,.4,77),(2.5,1,74)],[(.5,.4,74),(1,.4,77),(1.5,.4,79),(2.5,1.2,82)],[(0,.4,81),(.5,.4,79),(1,.4,76),(1.5,1.8,73)]][b%4]
        ligne(n,2 if b<8 else 3,[(t+a,l,k-(0 if b<8 else 12)) for a,l,k in P],92)
        if b%4==3:[n(4,k,t+3.5,.25,96) for k in(69,73,76)]
ecrire('jeu-2',138,[(0,26,70,42),(1,32,118,64),(2,11,100,80),(3,59,96,52),(4,61,84,76),(9,40,104,64)],espion,.12)
def course(n): # course contre la montre : cordes en croches, marimba, grosse caisse à chaque temps
    C=[(45,[57,60,64]),(41,[57,60,65]),(48,[55,60,64]),(43,[55,59,62])]*4
    for b,(r,A) in enumerate(C):
        t=b*4
        for i in range(8):n(1,r-12+(12 if i%2 else 0),t+i/2,.3,100)
        for i in range(16):n(0,([*A,A[1]])[i%4]+12,t+i/4,.16,92 if i%4==0 else 66)
        if b>=4:
            for i,a in enumerate((0,.75,1.5,2.25,3,3.5)):n(2,([*A,A[0]+12]*2)[i]+12,t+a,.25,96)
        for k in A:n(3,k,t,3.9,54)
        bat(n,t,(0,1,2,3),(1,3),(),(.5,1.5,2.5,3.5),[(SH,x,44) for x in H16])
        if b>=8:ligne(n,4,[[(t,1.4,76),(t+1.5,.4,74),(t+2,1.8,72)],[(t,1.4,77),(t+1.5,.4,76),(t+2,1.8,72)],[(t,1.4,79),(t+1.5,.4,77),(t+2,1.8,76)],[(t,1.4,74),(t+1.5,.4,76),(t+2,1.8,74)]][b%4],84)
        if b%8==7:[n(9,S,t+3+i/8,.1,60+i*7) for i in range(8)]
ecrire('jeu-3',128,[(0,48,86,40),(1,33,108,64),(2,12,112,84),(3,49,62,64),(4,68,82,58),(9,0,92,64)],course)
# --- entre les questions
def soleil(n): # reggae : orgue et guitare à contretemps
    C=[(43,[62,67,71]),(43,[62,67,71]),(48,[60,64,67]),(50,[62,66,69])]*4
    for b,(r,A) in enumerate(C):
        t=b*4
        for a,o,l in[(0,0,.8),(1,7,.4),(1.5,4,.4),(2.5,0,.4),(3,7,.4),(3.5,12,.3)]:n(1,r-12+o,t+a,l,108)
        for a in(1,3):[n(0,k,t+a,.18,92) for k in A]
        for a in(.5,1.5,2.5,3.5):[n(2,k,t+a,.2,72) for k in A]
        bat(n,t,(2,),(),H8,(),[(RIM,2,96),(CLo,.5,58),(CH,1.5,62),(CH,3.5,62),(CLo,3.75,56)])
        P=[[(0,.9,74),(1,.4,71),(1.5,1.4,67)],[(.5,.4,71),(1,.4,74),(1.5,.9,76),(3,.8,74)],[(0,.9,72),(1,.4,76),(1.5,1.6,79)],[(0,.4,78),(.5,.4,76),(1,1.4,74),(3,.5,69)]][b%4]
        ligne(n,3,[(t+a,l,k+(12 if b>=8 else 0)) for a,l,k in P],88)
ecrire('pause-1',92*1,[(0,27,92,40),(1,33,118,64),(2,16,72,88),(3,75 if False else 73,88,64),(9,0,96,64)],soleil,.08)
def disco(n): # disco : cordes, guitare funk, basse en octaves
    C=[(45,[60,64,67,69]),(50,[60,64,66,69]),(43,[59,62,66,69]),(48,[59,64,67,71])]*4
    for b,(r,A) in enumerate(C):
        t=b*4
        for i in range(8):n(1,r-12+(12 if i%2 else 0),t+i/2,.32,106)
        for a in(.5,.75,1.25,1.5,2.5,2.75,3.25,3.5):[n(0,k,t+a,.1,74) for k in A[1:]]
        [n(2,k,t,3.8,56) for k in A]
        bat(n,t,(0,1,2,3),(1,3),H16,(.5,1.5,2.5,3.5),[(CL,1,72),(CL,3,72)])
        P=[[(0,.4,76),(.5,.4,79),(1,.9,81),(2.5,.4,79),(3,.8,76)],[(0,1.4,78),(2,.4,76),(2.5,1.2,74)],[(0,.4,74),(.5,.4,78),(1,.9,79),(2.5,.4,78),(3,.8,74)],[(0,1.9,76),(2.5,.4,74),(3,.8,71)]][b%4]
        ligne(n,3,[(t+a,l,k) for a,l,k in P],84 if b>=8 else 66)
        if b>=8 and b%2:[n(4,k,t+a,.22,92) for a in(3,3.5) for k in A[1:]]
ecrire('pause-2',116,[(0,27,84,38),(1,33,112,64),(2,48,72,64),(3,48,92,72),(4,61,84,84),(9,0,94,64)],disco)
def fiesta(n): # latin : piano montuno, congas, trompette
    C=[(45,[57,60,64,69]),(50,[57,62,65,69]),(52,[56,59,62,68]),(45,[57,60,64,69])]*4
    for b,(r,A) in enumerate(C):
        t=b*4
        for a,o,l in((0,0,.9),(1.5,7,.9),(3,12,.8)):n(1,r-12+o,t+a,l,108)
        for i,a in enumerate((0,.5,1,1.5,2.5,3,3.5)):n(0,A[[0,2,3,1,3,2,1][i]],t+a,.35,88);n(0,A[[0,2,3,1,3,2,1][i]]+12,t+a,.35,84)
        cl=(0,1.5,3) if b%2==0 else (1,2)
        bat(n,t,(),(),(),(),[(75,a,84) for a in cl]+[(CH,a,70) for a in(.5,1,2.5)]+[(CLo,a,88) for a in(3,3.5)]+[(62,1.5,76)]+[(SH,x,52 if x%1 else 64) for x in H8]+[(CB,a,58) for a in(0,1,2,3)]+[(K,0,76),(K,1.5,70),(K,2,70)])
        if b>=4:
            P=[[(0,.4,76),(.5,.4,76),(1.5,.9,81),(3,.4,79)],[(0,.9,77),(1.5,.4,74),(2,1.6,77)],[(0,.4,76),(.5,.4,74),(1.5,.9,71),(3,.4,74)],[(0,2.4,72)]][b%4]
            ligne(n,2,[(t+a,l,k) for a,l,k in P],96 if b%8<4 else 84)
ecrire('pause-3',104,[(0,0,100,46),(1,32,116,64),(2,56,84,78),(9,0,104,64)],fiesta)
