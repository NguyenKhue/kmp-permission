# Draws docs/tong-quan.svg, the library at a glance. After a change: python3 docs/tong-quan.py > docs/tong-quan.svg
from html import escape as e
W=1180; X=40; out=[]
C={'app':('#EEEDFE','#534AB7','#26215C'),'lib':('#E3EEFB','#2A63A8','#0F2F57'),'sys':('#E1F5EE','#0F6E56','#04342C'),'set':('#FDF1DC','#9A6412','#4A2E05'),'ok':('#2F7D4F','#2F7D4F','#FFFFFF'),'stay':('#F1F1F1','#9A9A9A','#333333'),'st':('#FFFFFF','#8C8C8C','#1E1E1E')}
def T(x,y,s,size=14,w=400,c='#333',a='start',f=''): out.append(f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{w}" fill="{c}" text-anchor="{a}"{f}>{e(s)}</text>')
MONO=' font-family="ui-monospace, Menlo, monospace"'
def R(x,y,w,h,k,r=10): f,s,_=C[k]; out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{f}" stroke="{s}"/>')
def P(d): out.append(f'<path d="{d}" stroke="#555" stroke-width="1.5" fill="none" marker-end="url(#a)"/>')
def box(x,y,w,h,k,title,*sub,small=None,mono=False):
    R(x,y,w,h,k); c=C[k][2]; n=len(sub); t=y+h/2-(9*n)+5+(8 if small else 0)
    if small: T(x+14,t-20,small,11.5,700,C[k][1] if k!='ok' else '#fff')
    T(x+14,t,title,15,700,c,f=MONO if mono else '')
    for i,s in enumerate(sub): T(x+14,t+20+18*i,s,13,400,c)
def head(y,n,s,sub): T(X,y,f'{n}. {s}',21,700,'#1E1E1E'); T(X,y+23,sub,14.5,400,'#555')
y=46; T(X,y,'kmp-permission hoạt động thế nào',27,700,'#1E1E1E'); y+=26
T(X,y,'App chỉ nói “người dùng cần quyền này”. Thư viện lo khi nào hỏi, khi nào giải thích, khi nào dẫn vào Cài đặt.',15,400,'#444'); y+=24
x=X
for k,l in (('app','App của bạn'),('lib','Thư viện'),('sys','Hộp thoại của điện thoại'),('set','Cài đặt của điện thoại')):
    R(x,y,16,16,k,4); T(x+24,y+13,l,14); x+=50+6.9*len(l)
y+=62
# 1
head(y,1,'Ai làm gì','Mỗi lớp chỉ nói chuyện với lớp bên cạnh.'); y+=44
w,g,h=209,88,128; xs=[X+i*(w+g) for i in range(4)]
box(xs[0],y,w,h,'app','App','Có nút bấm','Vẽ popup theo ý mình','Chạy tính năng')
box(xs[1],y,w,h,'lib','PermissionFlow','Quyết định bước kế tiếp:','hỏi, giải thích,','vào Cài đặt hay dừng')
box(xs[2],y,w,h,'lib','PermissionController','Quy mọi câu trả lời về','7 trạng thái chung, qua module','từng quyền (camera, vị trí…)')
box(xs[3],y,w,h,'sys','Android / iPhone','Hiện hộp thoại xin quyền','Giữ quyền thật')
for i,(a,b) in enumerate((('bấm nút','popup nào,|kết quả'),('hãy hỏi','trạng thái'),('xin quyền','trả lời'))):
    a0=xs[i]+w; b0=xs[i+1]; m=(a0+b0)/2; P(f'M{a0+5} {y+46}H{b0-5}'); P(f'M{b0-5} {y+78}H{a0+5}'); T(m,y+37,a,12.5,600,'#444','middle')
    for j,s in enumerate(b.split('|')): T(m,y+96+15*j,s,12.5,600,'#444','middle')
y+=h+62
# 2
head(y,2,'Một lần bấm nút đi như thế nào','Thư viện đọc trạng thái hiện tại, rồi đi theo đúng một dòng dưới đây.'); y+=42
c0,c1,c2,c3=X,X+262,X+548,X+834; w0,w1=222,236; w3=W-X-c3
for cx,s in ((c0,'TRẠNG THÁI KHI BẤM'),(c1,'TIẾP THEO'),(c2,'RỒI'),(c3,'KẾT THÚC')): T(cx,y+12,s,12,700,'#777')
y+=26; H=78; G=12
def row(st,sub,a=None,b=None,end=None,la='',lb='',h=H):
    global y
    c=y+h/2; box(c0,y,w0,h,'st',st,*sub,mono=True); last=c0+w0
    for cx,it,l in ((c1,a,la),(c2,b,lb)):
        if it: P(f'M{last+5} {c}H{cx-5}'); k,sm,t,*s=it; box(cx,y,w1,h,k,t,*s,small=sm); last=cx+w1
        if it and l: T(cx+w1+25,c-8,l,12,600,'#555','middle')
    P(f'M{last+5} {c}H{c3-5}')
    n=len(end); hh=(h-6*(n-1))/n
    for i,(k,t) in enumerate(end):
        yy=y+i*(hh+6); R(c3,yy,w3,hh,k,8); T(c3+12,yy+hh/2+5,t,13.5,600,C[k][2])
    y+=h+G
SYS=('sys','ĐIỆN THOẠI','Hộp thoại xin quyền')
row('Granted',['Đã được cấp'],end=[('ok','Chạy tính năng ngay')])
row('NotDetermined',['Chưa hỏi, hoặc chỉ đóng'],SYS,end=[('ok','Cho: chạy tính năng'),('app','Cho một phần: popup Upgrade, 1 lần'),('stay','Không cho: dừng, đợi lần bấm sau')],h=104)
row('Denied',['Đã từ chối, còn hỏi được','(chỉ có ở Android)'],('app','POPUP CỦA APP · Rationale','Vì sao cần quyền','Nút Continue / Not now'),SYS,end=[('ok','Cho: chạy tính năng'),('stay','Không cho: dừng')])
row('PermanentlyDenied',['Từ chối hẳn, máy không','hỏi nữa'],('app','POPUP CỦA APP · Settings','Quyền đang tắt','Nút Open Settings / Not now'),('set','ĐIỆN THOẠI','Trang Cài đặt','Người dùng quay lại app'),end=[('ok','Đã bật: chạy tính năng'),('stay','Không đổi: để yên')])
row('Limited',['Mới cho một phần, ví dụ','vị trí gần đúng'],('sys','ĐIỆN THOẠI','Hỏi phần còn lại','nếu máy còn chịu hỏi'),('app','HẾT HỎI · UpgradeInSettings','Phần còn lại ở Cài đặt','Nút Open Settings / Not now'),end=[('ok','Cho đủ: chạy tính năng'),('stay','Giữ một phần: app tự quyết')])
row('Restricted',['Phụ huynh hoặc công ty','chặn'],('app','POPUP CỦA APP · Restricted','Máy này không cho phép','Nút OK'),end=[('stay','Dừng')])
row('Unavailable',['Máy không có'],end=[('stay','Dừng, app nên ẩn tính năng')])
y+=14
for n in ('Mỗi lượt luôn kết thúc bằng đúng một onResult, kèm trạng thái cuối cùng.','Mở Cài đặt là hết một lượt. Khi người dùng quay lại, app gọi flow.resume() để đi tiếp; lượt này có onResult riêng.','Với explainFirst = true, luôn có một popup của app trước hộp thoại của điện thoại, kể cả lần hỏi đầu tiên.','PermanentlyDenied trên Android là suy ra, nên thư viện thử hỏi trước; máy im lặng thì mới hiện popup Settings (trừ khi bật explainFirst).'):
    out.append(f'<circle cx="{X+4}" cy="{y-5}" r="3" fill="#777"/>'); T(X+16,y,n,14,400,'#444'); y+=24
y+=42
# 3
head(y,3,'Trạng thái từ đâu ra','iPhone nói thẳng. Android chỉ nói một phần, nên thư viện hỏi lần lượt từng câu và dừng ở câu đầu tiên có kết quả.'); y+=50
T(X,y+4,'Android',17,700,'#1E1E1E'); RX=776; T(RX,y+4,'iPhone',17,700,'#1E1E1E'); y+=20; top=y
qs=[('Máy có và được phép dùng?','','không',['Unavailable','Restricted']),('Đã được cấp?','hỏi Android','có',['Granted','Limited']),('Nên giải thích?','shouldShowRequestPermissionRationale','có',['Denied']),('Từng bị từ chối?','dấu thư viện tự lưu: AskedFlags','có',['PermanentlyDenied'])]
qw,qh,qg=340,62,30
def pill(x,y,s,w=170): R(x,y,w,28,'st',14); T(x+w/2,y+19,s,12.5,600,'#1E1E1E','middle',MONO)
for i,(q,sub,l,res) in enumerate(qs):
    R(X,y,qw,qh,'lib'); c=C['lib'][2]
    if sub: T(X+14,y+27,q,15,700,c); T(X+14,y+47,sub,12.5,400,c)
    else: T(X+14,y+37,q,15,700,c)
    c=y+qh/2; P(f'M{X+qw+5} {c}H{X+qw+75}'); T(X+qw+38,c-8,l,12.5,600,'#444','middle')
    if len(res)==2: pill(X+qw+82,c-31,res[0]); pill(X+qw+82,c+3,res[1])
    else: pill(X+qw+82,c-14,res[0])
    P(f'M{X+60} {y+qh+3}V{y+qh+qg-4}'); T(X+70,y+qh+20,'có' if i==0 else 'không',12.5,600,'#444'); y+=qh+qg
pill(X,y,'NotDetermined')
bottom=y+28; yy=top
for a,b in (('authorized','Granted'),('limited','Limited'),('notDetermined','NotDetermined'),('denied','PermanentlyDenied'),('restricted','Restricted')):
    R(RX,yy,140,38,'sys',8); T(RX+12,yy+24,a,13,600,C['sys'][2],f=MONO); P(f'M{RX+145} {yy+19}H{RX+185}'); pill(RX+192,yy+5,b,172); yy+=50
yy+=16
for s in ('Từ chối một lần là PermanentlyDenied:','iPhone không hỏi lại lần hai.','','Riêng vài quyền iOS không nói đủ (vị trí','chạy nền, Face ID, HomeKit, mạng nội bộ)','thì thư viện cũng nhớ “đã hỏi”.'): T(RX,yy,s,13.5,400,'#555'); yy+=19
y=max(bottom,yy)+28; Ht=int(y)
print(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {Ht}" width="{W}" height="{Ht}" font-family="system-ui, -apple-system, Segoe UI, Roboto, sans-serif" role="img"><title>kmp-permission hoạt động thế nào</title><defs><marker id="a" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="7" markerHeight="7" orient="auto"><path d="M1 1l6 3-6 3" fill="none" stroke="#555" stroke-width="1.4"/></marker></defs><rect width="{W}" height="{Ht}" fill="#FBFBFA"/>\n'+'\n'.join(out)+'\n</svg>')
