# Draws docs/toan-bo-luong.svg, every way through PermissionFlow. After a change of it:
#   python3 docs/toan-bo-luong.py > docs/toan-bo-luong.svg
from html import escape as e
X=40; NW=238; GAP=168; W=X*2+4*NW+3*GAP; out=[]
C={'app':('#EEEDFE','#534AB7','#26215C'),'ref':('#E3EEFB','#2A63A8','#0F2F57'),'sys':('#E1F5EE','#0F6E56','#04342C'),'set':('#FDF1DC','#9A6412','#4A2E05'),'ok':('#2F7D4F','#2F7D4F','#FFFFFF'),'stay':('#F1F1F1','#9A9A9A','#333333'),'st':('#FFFFFF','#8C8C8C','#1E1E1E')}
MONO=' font-family="ui-monospace, Menlo, monospace"'
def T(x,y,s,size=14,w=400,c='#333',a='start',f=''): out.append(f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{w}" fill="{c}" text-anchor="{a}"{f}>{e(s)}</text>')
def R(x,y,w,h,k,r=9): f,s,_=C[k]; out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{f}" stroke="{s}"/>')
# node = (kind, small, title, [subs], [(label, node)…])
def N(k,small,title,subs=(),kids=()): return (k,small,title,list(subs),list(kids))
def end(k,title,sub): return N(k,None,title,[sub])
def ref(t,sub=''): return N('ref',None,t,[sub] if sub else [])
def nh(n): return 20+(16 if n[1] else 0)+18+17*len(n[3])+(4 if n[1] else 0)
def height(n):
    kids=sum(height(k) for _,k in n[4])+10*max(0,len(n[4])-1)
    return max(nh(n),kids)
def draw(n,x,y):
    H=height(n); h=nh(n); k,small,title,subs,kids=n; c=C[k][2]; kh=sum(height(q) for _,q in kids)+10*max(0,len(kids)-1)
    cy=y+H/2; t=cy-h/2; R(x,t,NW,h,k); yy=t+10
    if small: yy+=12; T(x+12,yy,small,11,700,C[k][1]); yy+=6
    yy+=14; T(x+12,yy,title,14.5,700,c,f=MONO if k=='st' else '')
    for s in subs: yy+=17; T(x+12,yy,s,12.5,400,c)
    ky=y+(H-kh)/2; sx=x+NW; spine=sx+20
    for l,q in kids:
        qh=height(q); qy=ky+qh/2; nx=x+NW+GAP
        out.append(f'<path d="M{sx+3} {cy}H{spine}V{qy}H{nx-4}" stroke="#555" stroke-width="1.4" fill="none" marker-end="url(#a)"/>')
        ls=l.split('|')
        for i,s in enumerate(ls): T(spine+8,qy-6-14*(len(ls)-1)+(14*i if i==0 or len(ls)==1 else 14*i),s,12,600,'#444')
        draw(q,nx,ky); ky+=qh+10
def tree(n):
    global y
    draw(n,X,y); y+=height(n)+26
def head(s,*sub):
    global y
    y+=34; out.append(f'<path d="M{X} {y-34}H{W-X}" stroke="#D5D5D5"/>'); T(X,y+6,s,21,700,'#1E1E1E'); y+=14
    for q in sub: y+=19; T(X,y,q,14,400,'#555')
    y+=24
def notes(*ns):
    global y
    for n in ns: out.append(f'<circle cx="{X+4}" cy="{y-5}" r="3" fill="#777"/>'); T(X+16,y,n,14,400,'#444'); y+=24
G=lambda: end('ok','Chạy tính năng','Answered · Granted')
U=lambda: ref('Sang nhánh U','popup Upgrade: xin nốt phần còn lại')
Se=lambda w='popup Settings': ref('Sang nhánh S',w)
later='lần bấm sau: '
y=48; T(X,y,'kmp-permission: toàn bộ luồng',27,700,'#1E1E1E'); y+=27
T(X,y,'Mỗi cây bắt đầu từ trạng thái của quyền và đi sang phải đến chỗ kết thúc. Ở ô cuối, chữ nhỏ là PermissionResult: end · status.',14.5,400,'#444'); y+=22
x=X
for k,l in (('st','Trạng thái'),('app','Popup của app'),('sys','Hộp thoại của điện thoại'),('set','Cài đặt'),('ref','Sang nhánh khác'),('ok','Có quyền'),('stay','Dừng, chưa có đủ quyền')):
    R(x,y,16,16,k,4); T(x+23,y+13,l,13.5); x+=48+7*len(l)
y+=52
head('A. Người dùng bấm nút: flow.start()','explainFirst = false (mặc định).')
tree(N('st',None,'Granted',['Đã được cấp'],[('không hỏi gì',G())]))
tree(N('st',None,'NotDetermined',['Chưa hỏi bao giờ, chỉ đóng hộp thoại,','hoặc hết “Chỉ lần này”'],[('hỏi luôn',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',[],[
  ('cho',G()),
  ('cho một phần,|máy còn hỏi tiếp',U()),
  ('cho một phần,|máy không hỏi nữa',end('stay','Dừng · '+later+'nhánh S','Answered · Limited')),
  ('không cho|(Android)',end('stay','Dừng · '+later+'giải thích','Answered · Denied')),
  ('không cho|(iPhone)',end('stay','Dừng · '+later+'nhánh S','Answered · PermanentlyDenied')),
  ('chỉ đóng,|không chọn',end('stay','Dừng · '+later+'hỏi lại','Answered · NotDetermined')),
  ('Android không|hiện gì',Se('đã tắt từ trước khi có thư viện'))]))]))
tree(N('st',None,'Denied',['Chỉ Android: đã từ chối, còn hỏi được,','hoặc vừa bị tắt trong Cài đặt'],[('giải thích trước',N('app','POPUP CỦA APP · Rationale','Vì sao cần quyền',[],[
  ('Not now',end('stay','Dừng','Dismissed · Denied')),
  ('Continue',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',[],[
    ('cho',G()),
    ('cho một phần',U()),
    ('không cho,|Android 11+',end('stay','Dừng · '+later+'nhánh S','Answered · PermanentlyDenied')),
    ('không cho,|Android 10−',end('stay','Dừng · '+later+'giải thích','Answered · Denied')),
    ('tick “Không hỏi|lại”, Android 10−',end('stay','Dừng · '+later+'nhánh S','Answered · PermanentlyDenied')),
    ('chỉ đóng',end('stay','Dừng · '+later+'giải thích','Answered · Denied')),
    ('không hiện gì',Se())]))]))]))
tree(N('st',None,'PermanentlyDenied',['Từ chối hẳn'],[
  ('Android:|thử hỏi',N('sys','ĐIỆN THOẠI','Có hiện hộp thoại không?',['Android không nói trước'],[
    ('không hiện',Se()),
    ('có, vì đã chọn|“Luôn hỏi”',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',['Cho: Granted. Một phần: nhánh U.','Không cho hoặc chỉ đóng: dừng.']))])),
  ('iPhone:|không thử',Se())]))
tree(N('st',None,'Limited',['Mới cho một phần: vị trí gần đúng,','vài ảnh, chỉ khi dùng app…'],[
  ('máy còn hỏi|phần còn lại',N('sys','ĐIỆN THOẠI','Hỏi phần còn lại',[],[
    ('cho đủ',G()),
    ('giữ một phần',end('stay','Dừng · app tự quyết','Answered · Limited')),
    ('Android không|hiện gì',Se('popup UpgradeInSettings')),
    ('iPhone bỏ qua,|sau Allow Once',end('stay','Dừng · '+later+'nhánh S','Answered · Limited, không có gì hiện'))])),
  ('máy không|hỏi nữa',Se('popup UpgradeInSettings'))]))
tree(N('st',None,'Restricted',['Phụ huynh hoặc công ty chặn'],[('',N('app','POPUP CỦA APP · Restricted','Máy này không cho phép',[],[('OK',end('stay','Dừng','Dismissed · Restricted'))]))]))
tree(N('st',None,'Unavailable',['Máy hoặc đời hệ điều hành không có'],[('không hỏi gì',end('stay','Dừng · app nên ẩn tính năng','Answered · Unavailable'))]))
head('Nhánh U: vừa cho một phần','Chỉ hiện một lần, ngay sau câu trả lời “cho một phần”.')
tree(N('app','POPUP CỦA APP · Upgrade','Vì sao cần cả phần còn lại',[],[
  ('Not now',end('stay','Dừng · app tự quyết','Dismissed · Limited')),
  ('Continue',N('sys','ĐIỆN THOẠI','Hỏi phần còn lại',['Vị trí chạy nền trên Android 11+:','mở thẳng trang Cài đặt'],[
    ('cho đủ',G()),
    ('giữ một phần',end('stay','Dừng · app tự quyết','Answered · Limited')),
    ('Android không|hiện gì',Se('popup UpgradeInSettings')),
    ('iPhone bỏ qua,|sau Allow Once',end('stay','Dừng · '+later+'nhánh S','Answered · Limited, không có gì hiện'))]))]))
head('Nhánh S: chỉ Cài đặt mới đổi được','Popup là Settings khi chưa có quyền, là UpgradeInSettings khi đã có một phần.')
tree(N('app','POPUP · Settings / UpgradeInSettings','Bật trong Cài đặt',[],[
  ('Not now',end('stay','Dừng','Dismissed · trạng thái cũ')),
  ('Open Settings',N('set','ĐIỆN THOẠI','Trang Cài đặt',['Lượt này kết thúc ngay:','OpenedSettings · trạng thái lúc đó'],[
    ('quay lại app,|app gọi resume()',ref('Sang phần B')),
    ('app không gọi|resume()',end('stay','Đợi lần bấm sau','không có kết quả thứ hai')),
    ('iOS khởi động|lại app',end('stay','App mở lại từ đầu','app tự đọc trạng thái'))]))]))
head('B. Quay lại từ Cài đặt: flow.resume()','Chỉ có tác dụng khi chính flow này vừa mở Cài đặt; lúc khác gọi cũng không sao. Lượt này có onResult riêng, và không lặp lại popup vừa đóng.')
tree(N('st','ĐỌC LẠI TRẠNG THÁI','Bây giờ là',[],[
  ('Granted',G()),
  ('Limited',end('stay','Dừng, họ đã chọn vậy','Answered · Limited')),
  ('NotDetermined',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',['rồi như phần A; máy không hiện','gì thì dừng, không popup'])),
  ('Denied',N('app','POPUP CỦA APP · Rationale','Vì sao cần quyền',['rồi như Denied ở phần A'])),
  ('Permanently-|Denied, Android',N('sys','ĐIỆN THOẠI','Thử hỏi một lần',[],[
     ('hiện, vì chọn|“Luôn hỏi”',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',['rồi như phần A'])),
     ('không hiện:|chưa đổi gì',end('stay','Dừng, không popup','Answered · PermanentlyDenied'))])),
  ('Permanently-|Denied, iPhone',end('stay','Dừng, không popup','Answered · PermanentlyDenied')),
  ('Restricted,|Unavailable',end('stay','Dừng, không popup','Answered · trạng thái đó'))]))
head('C. Khi bật explainFirst = true','Không hộp thoại nào của điện thoại hiện ra trước khi app giải thích. Chỉ vẽ chỗ khác với phần A và B; còn lại giống hệt.')
tree(N('st',None,'NotDetermined / Denied',['Khi bấm nút, và cả khi quay lại','từ Cài đặt'],[('giải thích trước',N('app','POPUP CỦA APP · Rationale','Vì sao cần quyền',[],[
  ('Not now',end('stay','Dừng, chưa hỏi gì','Dismissed · trạng thái cũ')),
  ('Continue',N('sys','ĐIỆN THOẠI','Hộp thoại xin quyền',['rồi như phần A']))]))]))
tree(N('st',None,'PermanentlyDenied',['Khi bấm nút'],[('không thử hỏi',Se())]))
tree(N('st',None,'Limited',['Khi bấm nút'],[
  ('máy còn hỏi|phần còn lại',N('app','POPUP CỦA APP · Rationale','Vì sao cần cả phần còn lại',[],[
    ('Not now',end('stay','Dừng','Dismissed · Limited')),
    ('Continue',N('sys','ĐIỆN THOẠI','Hỏi phần còn lại',['rồi như Limited ở phần A']))])),
  ('máy không|hỏi nữa',Se('popup UpgradeInSettings'))]))
y+=4
notes('Quay lại từ Cài đặt: PermanentlyDenied đi như phần B, hỏi máy luôn, vì app vừa giải thích ngay trước khi mở Cài đặt.',
 'Vị trí chạy nền vẫn luôn có popup riêng trước khi xin: Android hỏi vị trí thường trước, rồi mới tới nhánh U.')
head('D. Xin nhiều quyền cùng lúc','Ví dụ camera và micro để quay video.'); y+=4
notes('Có quyền nào là Denied thì hiện một popup Rationale duy nhất, nói về mọi quyền sắp hỏi, rồi điện thoại hỏi lần lượt từng quyền.',
 'Sau khi hỏi, popup đi theo thứ tự: Rationale, Upgrade, Settings, UpgradeInSettings, Restricted. Mỗi popup chỉ nói về quyền của nó, quyền khác chờ sau.',
 'Một quyền bị từ chối không cản quyền kia được hỏi. Nhưng “Not now” hoặc “Open Settings” thì kết thúc cả lượt.',
 'Cả lượt chỉ có một onResult. status là Granted khi tất cả được cấp; nếu không, là trạng thái của quyền đầu tiên còn thiếu.',
 'Quay lại từ Cài đặt: quyền vừa nói tới vẫn thiếu thì để yên cả các quyền khác; đã bật rồi thì mới hỏi tiếp quyền còn lại.')
y+=18
head('E. Ngoài luồng'); y-=8
notes('Bấm nút khi lượt trước chưa xong: bỏ qua.',
 'App quên khai báo trong manifest hoặc Info.plist: báo lỗi IllegalStateException, nêu tên chỗ thiếu. Nút vẫn bấm lại được.',
 'Màn hình bị đóng giữa chừng (scope kết thúc): không có onResult. Muốn sống lâu hơn màn hình thì tạo flow trong ViewModel.',
 'App bị tắt lúc popup đang mở: lưu prompt lại rồi truyền vào initialPrompt, flow đi tiếp từ đó.',
 '“Không hiện gì” trên Android là đoán theo thời gian: câu “không” về trong 0,7 giây (1,5 giây nếu đã từng bị từ chối). iPhone cũng dùng mốc 0,7 giây.')
Ht=int(y+14)
print(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {Ht}" width="{W}" height="{Ht}" font-family="system-ui, -apple-system, Segoe UI, Roboto, sans-serif" role="img"><title>kmp-permission: toàn bộ luồng</title><defs><marker id="a" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="7" markerHeight="7" orient="auto"><path d="M1 1l6 3-6 3" fill="none" stroke="#555" stroke-width="1.4"/></marker></defs><rect width="{W}" height="{Ht}" fill="#FBFBFA"/>\n'+'\n'.join(out)+'\n</svg>')
