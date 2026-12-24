import wave,struct
from PIL import Image,ImageDraw
def snd(n,notes,v=9000):
    R=22050;o=[]
    for f0,f1,ms in notes:
        N=R*ms//1000;p=0
        for i in range(N):
            f=f0+(f1-f0)*i/N;p+=f/R
            o.append(int((v if p%1<.5 else -v)*min(1,(N-i)/200)) if f0 else 0)
    w=wave.open(f'res/raw/{n}.wav','wb');w.setparams((1,2,R,0,'NONE',''));w.writeframes(struct.pack(f'<{len(o)}h',*o));w.close()
snd('brick',[(880,880,35)],7000);snd('paddle',[(440,440,35)],7000);snd('blip',[(700,700,30)],6000)
snd('bonus',[(660,660,50),(880,880,50),(1320,1320,110)]);snd('die',[(440,90,500)])
snd('fanfare',[(523,523,90),(659,659,90),(784,784,90),(1047,1047,240)]);snd('level',[(523,523,70),(784,784,70),(1047,1047,140)])
im=Image.new('RGBA',(16,16),(10,14,28,255));d=ImageDraw.Draw(im)
for r,c in enumerate([(255,59,59),(255,224,46),(57,255,90)]):
    for k in range(3):
        if (r,k)!=(2,1):d.rectangle((1+k*5,2+r*2+r//9,4+k*5,2+r*2),fill=c+(255,))
d.rectangle((8,9,9,10),fill=(255,255,255,255));d.rectangle((4,13,11,13),fill=(255,255,255,255));d.point([(4,13),(11,13)],fill=(46,230,255,255))
im.resize((192,192),0).save('res/mipmap-xxhdpi/icon.png')
