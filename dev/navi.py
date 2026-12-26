import glob,os
D=os.path.dirname(os.path.abspath(__file__)) # run in pkg/
P='files/porter/delta/HKMC_Navi_ExSL.delta'
t=open(P,encoding='utf-8',newline='').read()
def once(a,b):
    global t
    assert t.count(a)==1,(t.count(a),a); t=t.replace(a,b)
# 0.0.1 (approval 132): which route the car's own navigation follows (sOwnRoute) by two places in the function of the K7's stock app (V039), not by
# the function whole as an override: the same dex comes out, and no code of the maker is in the package
once("""K postMessage(IIILjava/lang/String;)V
M 89766c1dc386a1e5 0 2
H 466 466 464 468 fc27fc979f3ff87e 2
const/4 v2, 0x1
sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
H 553 553 551 555 3798a29f2b22d2af 2
""","""K postMessage(IIILjava/lang/String;)V
M 9cc8a00c36b6ff6f 0 2
H 410 410 408 412 685deb8f41d517d9 2
const/4 v2, 0x1
sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
H 522 522 520 524 95c2f78b986880b4 2
""")
K='Lepp/Stock;'
g='invoke-static {}, Lcom/mnsoft/navi/b/i;->projectionRoute()Z\nmove-result v0\n'
once('H 1 1 0 3 d6aea27516bfcfed 19\n'+g,'H 1 1 0 3 d6aea27516bfcfed 22\n'+g+'invoke-static {v0}, %s->phone(Z)Z\nmove-result v0\ninvoke-static/range {p0 .. p4}, %s->data(I[I[D[Ljava/lang/String;[B)V\n'%(K,K))
once('H 49 49 47 51 dcad58474ed3ceb1 3\n','H 49 49 47 51 dcad58474ed3ceb1 4\ninvoke-static {p0, p1}, %s->bytes([BI)V\n'%K)
once('H 95 95 93 97 4ddf751116816fd0 5\n','H 95 95 93 97 4ddf751116816fd0 6\ninvoke-static {p0, p1}, %s->bytes([BI)V\n'%K)
once('H 1 1 0 3 901d3d6c06f45bb6 9\n','H 1 1 0 3 901d3d6c06f45bb6 10\ninvoke-static {p0, p1}, %s->frame([BI)V\n'%K)
once('H 1 1 0 3 d4e2a6a015372245 5\n','H 1 1 0 3 d4e2a6a015372245 6\ninvoke-static {p0, p1}, %s->frame([BI)V\n'%K)
# 1.6.3: the car's own remaining distance to the turn (message/a.b type 0x17E6, NavigationCluster.updateRemainDis), logged before the projection's check
g2='invoke-static {}, Lcom/mnsoft/navi/b/i;->projectionRoute()Z\nmove-result v0\nif-nez v0, \x022\x03\n'
once('H 86 86 84 88 f68013b6629ba37f 3\n'+g2,'H 86 86 84 88 f68013b6629ba37f 4\ninvoke-static {p0, p1}, %s->inside(I[I)V\n'%K+g2)
once('D Lcom/mnsoft/navi/b/i;\n','D Lcom/mnsoft/navi/NativeCall;\nD Lcom/mnsoft/navi/b/i;\n')
z=''
for f in sorted(glob.glob(D+'/stk/smali/epp/*.smali')):
    c=open(f,encoding='utf-8').read().rstrip('\n'); b=os.path.basename(f)
    z+='N Lepp/%s; epp/%s %d\n%s\n'%(b[:-6],b,c.count('\n')+1,c)
once('N Lepp/Gate; ',z+'N Lepp/Gate; ')
once('R Lepp/Gate; ROUND','R %s bytes([BI)V\nR %s data(I[I[D[Ljava/lang/String;[B)V\nR %s frame([BI)V\nR %s inside(I[I)V\nR %s phone(Z)Z\nR Lcom/mnsoft/navi/NativeCall; getCurrentContext()Landroid/content/Context;\nR Lcom/mnsoft/navi/NativeCall; sendClusterData(I[I[D[Ljava/lang/String;[B)V\nR Lepp/Gate; ROUND'%(K,K,K,K,K))
open(P,'w',encoding='utf-8',newline='').write(t)
