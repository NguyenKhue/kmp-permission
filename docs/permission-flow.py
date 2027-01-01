# Draws docs/permission-flow-android.svg and docs/permission-flow-ios.svg. After a change of PermissionFlow:
#   for os in android ios; do python3 docs/permission-flow.py $os > docs/permission-flow-$os.svg; done
import sys
from html import escape as e
OS=sys.argv[1]; A=OS=='android'; N='Android' if A else 'The iPhone'
W=1180; out=[]; y=0
C={'app':('#EEEDFE','#534AB7','#26215C'),'sys':('#E1F5EE','#0F6E56','#04342C'),'set':('#FDF1DC','#9A6412','#4A2E05'),'ok':('#2F7D4F','#2F7D4F','#FFFFFF'),'stay':('#F1F1F1','#9A9A9A','#333333'),'who':('#FFFFFF','#C4C4C4','#1E1E1E')}
def T(x,y,s,size=14,w=400,c='#333',a='start'): out.append(f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{w}" fill="{c}" text-anchor="{a}">{e(s)}</text>')
def R(x,y,w,h,f,s,r=10): out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{f}" stroke="{s}"/>')
def who(x,y,h,title,*sub):
    R(x,y,230,h,*C['who'][:2]); n=len(sub); t=y+h/2-9*n+6
    T(x+16,t,title,16,700,'#1E1E1E')
    for i,s in enumerate(sub): T(x+16,t+20+18*i,s,13,400,'#555')
H=92
def card(x,y,kind,head,title,buttons,w=230):
    f,s,t=C[kind]; R(x,y,w,H,f,s); T(x+14,y+20,head,11.5,600,s); T(x+14,y+42,title,15,700,t)
    bx=x+14; bw=(w-28-8*(len(buttons)-1))/len(buttons)
    for i,b in enumerate(buttons):
        R(bx,y+55,bw,26,s if i==0 else '#FFFFFF',s,13); T(bx+bw/2,y+72.5,b,12.5,600,'#FFFFFF' if i==0 else t,'middle'); bx+=bw+8
def end(x,y,kind,t,w=180,h=40): R(x,y,w,h,*C[kind][:2],r=20); T(x+w/2,y+h/2+5,t,14,700 if kind=='ok' else 600,C[kind][2],'middle')
def arr(x1,y1,x2,y2,label=None):
    m=x1+24
    d=f'M{x1+5} {y1}H{x2-6}' if y1==y2 else f'M{x1+5} {y1}H{m}V{y2}H{x2-6}'
    out.append(f'<path d="{d}" stroke="#555" stroke-width="1.5" fill="none" marker-end="url(#a)"/>')
    if label: T(x2-4,y2-8,label,11.5,500,'#555','end')
X0,X1,X2,X3=40,302,594,960
why=lambda x,y:card(x,y,'app','THE APP · Rationale','Why we need it',['Continue','Not now'] if A else ['Continue'])
off=lambda x,y:card(x,y,'app','THE APP · Settings','It is switched off',['Open Settings','Not now'])
ask=lambda x,y,t=None:card(x,y,'sys',('ANDROID' if A else 'THE IPHONE')+' ASKS',t or 'Allow this app to …?',['Allow','Don’t allow'])
def gap(n=20):
    global y; y+=n
y=44; T(40,y,f'Asking for a permission on {"Android" if A else "an iPhone"}',27,700,'#1E1E1E')
y+=27; T(40,y,'Every row is one situation when the user taps the button that needs it, for example “Record”. It shows the way of a yes.',15)
y+=22; T(40,y,'“Not now” and “Don’t allow” always end the same way: the user stays on the page, and nothing more comes up until the next tap.',15)
y+=18
x=40
for k,l in (('app','popup drawn by the app'),('sys',f'question of {"Android" if A else "the iPhone"}'),('set','the phone’s Settings')):
    R(x,y,16,16,*C[k][:2],r=4); T(x+24,y+13,l,14); x+=44+8*len(l)
y+=36
# 1
who(X0,y,H,'Never asked',*(['or the question was only closed,','or “Only this time” is over'] if A else [])); arr(X0+230,y+46,X1,y+46); ask(X1,y); arr(X1+230,y+46,X2,y+46,'Allow'); end(X2,y+26,'ok','The feature opens'); y+=H; gap()
if A:
    who(X0,y,H,'Refused once','or switched off in Settings'); arr(X0+230,y+46,X1,y+46); why(X1,y); arr(X1+230,y+46,X2,y+46,'Continue'); ask(X2,y); arr(X2+230,y+46,X3,y+46,'Allow'); end(X3,y+26,'ok','The feature opens'); y+=H; gap()
# settings
h=168 if A else 112
who(X0,y+(h-H)/2,H,'Refused twice' if A else 'Refused once',*(['Android asks no more'] if A else ['or switched off in Settings:','the iPhone asks no more']))
c=y+h/2; arr(X0+230,c,X1,c); off(X1,c-46); arr(X1+230,c,X2,c,'Open')
f,s,t=C['set']; R(X2,c-36,230,72,f,s); T(X2+14,c-14,'SETTINGS OF THE PHONE',11.5,600,s); T(X2+14,c+10,'The user comes back',15,700,t)
res=[('Switched on','ok','The feature opens')]+([('“Ask every time”','sys','Android asks')] if A else [])+[('Nothing changed','stay','Stays on the page')]
step=64; y0=c-step*(len(res)-1)/2
for i,(l,k,tx) in enumerate(res):
    yy=y0+i*step; m=X2+230+20
    out.append(f'<path d="M{X2+235} {c}H{m}V{yy}H{X3-6}" stroke="#555" stroke-width="1.5" fill="none" marker-end="url(#a)"/>'); T(m+8,yy-8,l,12,500,'#555')
    end(X3,yy-20,k,tx)
y+=h; gap()
# part
who(X0,y,H,'Allowed only a part','just now, in the question above:','the approximate location'); arr(X0+230,y+46,X1,y+46); card(X1,y,'app','THE APP, ONCE · Upgrade','Why we need all of it',['Continue','Not now'] if A else ['Continue']); arr(X1+230,y+46,X2,y+46,'Continue'); ask(X2,y,'Allow the exact location?'); arr(X2+230,y+46,X3,y+46,'Allow'); end(X3,y+26,'ok','The feature opens'); y+=H; gap()
who(X0,y,H,'Kept only a part','and the system does not ask','for the rest' + ('' if A else ', such as all photos')); arr(X0+230,y+46,X1,y+46); card(X1,y,'app','THE APP · UpgradeInSettings','The rest is in Settings',['Open Settings','Not now']); arr(X1+230,y+46,X2,y+46,'Open'); T(X2+6,y+51,'as with “Settings” above',14,400,'#555'); y+=H; gap()
who(X0,y,H,'Blocked','by a parent or a company'); arr(X0+230,y+46,X1,y+46); card(X1,y,'app','THE APP · Restricted','Not allowed on this phone',['OK']); arr(X1+230,y+46,X2,y+46); end(X2,y+26,'stay','Stays on the page'); y+=H
gap(46); out.append(f'<path d="M40 {y-20}H{W-40}" stroke="#D5D5D5"/>')
y+=8; T(40,y,'When the app explains first: explainFirst = true',20,700,'#1E1E1E'); y+=22
T(40,y,f'For a permission the button does not explain by itself. {N} then never asks before the app has explained:',15); y+=18
who(X0,y,H,'Never asked'); arr(X0+230,y+46,X1,y+46); why(X1,y); arr(X1+230,y+46,X2,y+46,'Continue'); ask(X2,y); arr(X2+230,y+46,X3,y+46,'Allow'); end(X3,y+26,'ok','The feature opens'); y+=H+30
notes=(['After a refusal the popup that leads to Settings is the explanation: when the user is back, Android asks at once, as above.','How the library knows that Android asks no more: Android does not say it. A “no” that comes back at once, faster than anybody can tap, was not a person’s.'] if A else ['The reason also stands in the question of the iPhone itself (Info.plist), so most apps need no popup of their own before it.','After a permission such as the camera is switched on in Settings, iOS starts the app anew. The app then has to find its own way back.','For the location, Settings also has “Ask Next Time”: back in the app the iPhone asks again, with explainFirst after the app’s popup.'])
for n in notes: T(40,y,n,13.5,400,'#555'); y+=21
Ht=int(y+10)
print(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {Ht}" width="{W}" height="{Ht}" font-family="system-ui, -apple-system, Segoe UI, Roboto, sans-serif" role="img"><title>Asking for a permission on {"Android" if A else "an iPhone"}</title><defs><marker id="a" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="7" markerHeight="7" orient="auto"><path d="M1 1l6 3-6 3" fill="none" stroke="#555" stroke-width="1.4"/></marker></defs><rect width="{W}" height="{Ht}" fill="#FBFBFA"/>\n'+'\n'.join(out)+'\n</svg>')
