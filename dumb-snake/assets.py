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
snd('eat',[(520,520,40),(780,780,60)]);snd('bonus',[(660,660,50),(880,880,50),(1320,1320,110)])
snd('die',[(440,90,500)]);snd('blip',[(700,700,30)],6000)
snd('fanfare',[(523,523,90),(659,659,90),(784,784,90),(1047,1047,240)])
im=Image.new('RGBA',(16,16),(10,14,28,255));d=ImageDraw.Draw(im)
g=(57,255,90,255)
for b in [(2,11,11,13),(9,7,11,13),(3,7,11,9),(3,3,5,9),(3,3,9,5)]:d.rectangle(b,fill=g)
d.rectangle((9,2,11,5),fill=(255,224,46,255));d.point((10,3),fill=(0,0,0,255));d.rectangle((13,2,14,4),fill=(255,59,59,255));d.point((14,1),fill=(20,184,58,255))
im.resize((192,192),0).save('res/mipmap-xxhdpi/icon.png')
