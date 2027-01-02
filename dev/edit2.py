import glob,os,re
D=os.path.dirname(os.path.abspath(__file__)) # run in pkg/
P='files/porter/delta/HKMC_DiPO.delta'
t=open(P,encoding='utf-8',newline='').read()
assert '\r' not in t
U='Lcom/daudio/app/dipo/e/u;'
def method(sig):
    m=re.search(r'^A '+re.escape(sig)+r' (\d+)\n',t,re.M); n=int(m[1]); ls=t[m.end():].split('\n')[:n]
    assert ls[-1]=='.end method'; return m.start(),m.end()+len('\n'.join(ls)),ls
s,e,ls=method('aheadIcon(IIII)I')
b='\n'.join(ls)
def sub(old,new):
    global b
    assert b.count(old)==1,(b.count(old),old); b=b.replace(old,new)
def I(*x): return ''.join('    '+l+'\n\n' if not l.startswith('#') else '    '+l+'\n' for l in x)
# 1) plain turns: bands instead of three exact angles (slight <=67, turn <=112, sharp above; no angle: turn)
a=b.index('    if-ne p0, v1, :ic_right\n'); z=b.index('    :ic_straight\n')
b=b[:a]+I('if-ne p0, v1, :ic_right','if-eqz p3, :ic_endl','invoke-static {p3}, %s->bend(I)I'%U,'move-result v1','const/16 v0, 0x47','sub-int/2addr v0, v1','return v0')\
 +I(':ic_right','const/4 v1, 0x2','if-ne p0, v1, :ic_straight','if-eqz p3, :ic_endr','invoke-static {p3}, %s->bend(I)I'%U,'move-result v1','const/16 v0, 0x42','add-int/2addr v0, v1','return v0')+b[z:]
# 2) Korean numbers for ramps and motorway exits
sub('    :ic_ramp\n    const/16 v0, 0x56\n','    # Korean stock: 160 on-ramp, 161 to the right, 162 to the left\n    :ic_ramp\n    const/16 v0, 0xa0\n\n    if-eqz p3, :ic_rampout\n\n    const/16 v0, 0xa1\n\n    if-gtz p3, :ic_rampout\n\n    const/16 v0, 0xa2\n\n    :ic_rampout\n')
sub('    :ic_exitr\n    const/16 v0, 0x51\n','    :ic_exit\n    const/16 v0, 0xa3\n\n    return v0\n\n    :ic_exitr\n    const/16 v0, 0xa4\n')
sub('    :ic_exitl\n    const/16 v0, 0x52\n','    :ic_exitl\n    const/16 v0, 0xa5\n')
sub('    :ic_round\n    const/16 v0, 0x66\n','    :ic_round\n    const/16 v0, 0x42\n\n    const/4 v1, 0x7\n\n    if-eq p0, v1, :ic_rout\n\n    const/16 v0, 0x66\n')
sub('        0x8 -> :ic_exitr\n','        0x8 -> :ic_exit\n')
sub('        0x33 -> :ic_ramp\n','        0x33 -> :ic_exit\n')
L2=U
bend='''.method private static bend(I)I
    .registers 3

    if-gez p0, :bd_abs

    neg-int p0, p0

    :bd_abs
    const/16 v0, 0xb4

    if-le p0, v0, :bd_band

    rsub-int p0, p0, 0x168

    :bd_band
    const/4 v1, 0x0

    const/16 v0, 0x43

    if-le p0, v0, :bd_out

    const/4 v1, 0x1

    const/16 v0, 0x70

    if-le p0, v0, :bd_out

    const/4 v1, 0x2

    :bd_out
    return v1
.end method'''
# 1.0.99 (approval 303): the turn of this number once more, as the lanes' message does it (repush, from e/u.d): epp/KorTbt asks for it on the
# thread of the phone's updates when the map's answer has changed the picture that is up
redraw='''.method public static redraw(I)V
    .registers 3

    sget-object v0, Lcom/daudio/app/dipo/e/u;->sNavi:Lcom/daudio/app/dipo/e/u;

    if-eqz v0, :rd_out

    iget-boolean v1, v0, Lcom/daudio/app/dipo/e/u;->mSess:Z

    if-eqz v1, :rd_out

    invoke-direct {v0, p0}, Lcom/daudio/app/dipo/e/u;->repush(I)V

    :rd_out
    return-void
.end method'''
# 1.1.0 (approval 310): the phone guides and its route does not come: epp/KorTbt gets the app's cluster, and whether the car's own navigation guides
search='''.method public static search()V
    .registers 4

    sget-object v0, Lcom/daudio/app/dipo/e/u;->sNavi:Lcom/daudio/app/dipo/e/u;

    if-eqz v0, :se_out

    iget-boolean v1, v0, Lcom/daudio/app/dipo/e/u;->mSess:Z

    if-eqz v1, :se_out

    const/4 v2, 0x0

    invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->bC()Lcom/daudio/app/dipo/service/DipoService;

    move-result-object v1

    if-eqz v1, :se_go

    invoke-virtual {v1}, Lcom/daudio/app/dipo/service/DipoService;->eE()Z

    move-result v2

    :se_go
    iget-object v1, v0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;

    iget-object v3, v0, Lcom/daudio/app/dipo/e/u;->Ak:Lcom/hkmc/cluster/NavigationCluster;

    invoke-static {v1, v3, v2}, Lepp/KorTbt;->searching(Landroid/content/Context;Lcom/hkmc/cluster/NavigationCluster;Z)V

    :se_out
    return-void
.end method'''
glue=open(D+'/kor/glue.smali').read().rstrip('\n')
K='Lepp/KorTbt;'
blk=lambda sig,x:'A %s %d\n%s'%(sig,x.count('\n')+1,x)
t=t[:s]+blk('aheadIcon(IIII)I',b)+'\n'+blk('bend(I)I',bend)+'\n'+blk('kor(ILjava/lang/Integer;Lcom/daudio/app/dipo/e/c;)[I',glue)+'\n'+blk('redraw(I)V',redraw)+'\n'+blk('search()V',search)+t[e:]
def once(o,n):
    global t
    assert t.count(o)==1,(t.count(o),o); t=t.replace(o,n)
send=['invoke-direct {p0, v1, p1, p2}, %s->kor(ILjava/lang/Integer;Lcom/daudio/app/dipo/e/c;)[I'%U,'move-result-object v9','const/4 v8, 0x0','aget v1, v9, v8','const/4 v8, 0x1','aget v2, v9, v8','const/4 v8, 0x2','aget v3, v9, v8','int-to-float v3, v3','const/high16 v8, 0x40f00000','mul-float/2addr v3, v8',
 # the stock's search picture (9, 10) has no distance: side 65535, error -3, unit 15
 # the old turn's distance: the phone's distance between the turns stands in, converted as the stock converts the distance (rawUnit, rawValue)
 'sget v10, %s->fill:I'%K,'if-lez v10, :kor_nofill','invoke-direct {p0, v10}, %s->rawUnit(I)I'%U,'move-result v11',
 'invoke-static {v10, v11}, %s->shown(II)I'%K,'move-result v10','invoke-static {v10, v11}, %s->unitOf(II)I'%K,'move-result v11',
 'invoke-static {v10, v11}, %s->rawValue(II)F'%U,'move-result v4','invoke-static {v11}, %s->unit(I)I'%K,'move-result v7','const/4 v5, 0x0','goto :kor_busy',':kor_nofill',
 'sget v8, %s->busy:I'%K,'if-eqz v8, :kor_busy',
 # 2: the stock's compass, no distance as its frame has it (dist 0.0, unit 0, combi 0)
 'const/4 v11, 0x2','if-ne v8, v11, :kor_blank','const/4 v2, 0x0','const/4 v4, 0x0','const/4 v5, 0x0','const/4 v6, 0x0','const/4 v7, 0x0','goto :kor_busy',':kor_blank',
 'const v2, 0xffff','const/4 v4, 0x0','const/4 v5, -0x3','const/16 v7, 0xf',':kor_busy',
 'const/4 v8, 0x3','aget v8, v9, v8','const/4 v9, 0x0','if-nez v8, :kor_near','const/4 v9, -0x1',':kor_near',
 # 1.6.4 (A10): the stock's direction 255 and combiSideStreet 15 (KorTbt.frame): 2 both, 1 the combi only
 'invoke-static {v1, v8}, %s->frame(II)I'%K,'move-result v10','if-eqz v10, :kor_frame','const/16 v6, 0xf','const/4 v11, 0x1','if-eq v10, v11, :kor_frame',
 'const/high16 v3, -0x3f100000',':kor_frame']
once('H 1098 1098 1096 1100 c2149180f3f87d78 12\n','H 1098 1098 1096 1100 c2149180f3f87d78 %d\n'%(12+len(send)))
h=':nem_tbt_hasdist\nconst/4 v2, 0x0\n'; once(h,h+'\n'.join(send)+'\n')
d0='invoke-direct {p0, v0}, %s->rawUnit(I)I\nmove-result v8\ninvoke-static {v0, v8}, %s->rawValue(II)F\nmove-result v4\ngoto/16 \x02142\x03\n'%(U,U)
once('H 112 113 110 115 23ab753c16ea0286 19\n','H 112 113 110 115 23ab753c16ea0286 23\n')
once(d0,d0.replace('move-result v8\ninvoke-static {v0, v8}, %s->rawValue'%U,'move-result v8\ninvoke-static {v0, v8}, %s->shown(II)I\nmove-result v0\ninvoke-static {v0, v8}, %s->unitOf(II)I\nmove-result v8\ninvoke-static {v0, v8}, %s->rawValue'%(K,K,U)))
h='H 1099 1099 1097 1101 9df2f5e3a653b0ed 6\n'; once(h,h.replace(' 6\n',' 7\n')+'sget v1, %s->far:I\n'%K)
# HUD list name: the instruction when the phone gave no road
i=t.index('A hudName('); j=t.index('A sendHud(I'); hn=t[i:j]
hn2=hn.replace("    move-result-object v0\n\n    return-object v0\n.end method","    move-result-object v0\n\n    if-eqz v0, :hn_desc\n\n    invoke-virtual {v0}, Ljava/lang/String;->length()I\n\n    move-result v1\n\n    if-eqz v1, :hn_desc\n\n    return-object v0\n\n    :hn_desc\n    invoke-static {p0}, Lcom/daudio/app/dipo/e/v;->desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;\n\n    move-result-object v0\n\n    return-object v0\n.end method")
assert hn2!=hn; n0=int(hn.split('\n')[0].split()[-1]); hl=hn2.rstrip('\n').split('\n'); hl[0]=hl[0].rsplit(' ',1)[0]+' %d'%(len(hl)-1); t=t.replace(hn,'\n'.join(hl)+'\n')
z=''
for f in sorted(glob.glob(D+'/kor/smali/epp/Kor*.smali')):
    c=open(f,encoding='utf-8').read().rstrip('\n'); n_=os.path.basename(f); z+='N Lepp/%s; epp/%s %d\n%s\n'%(n_[:-6],n_,c.count('\n')+1,c)
assert t.count('N Lepp/Gate; ')==1
t=t.replace('N Lepp/Gate; ',z+'N Lepp/Gate; ')
assert t.count('R %s applyLanes('%U)==1
t=t.replace('R %s aheadIcon(IIII)I\n'%U,'R %s aheadIcon(IIII)I\nR %s aO(Ljava/lang/String;)V\nR %s bend(I)I\nR %s kor(ILjava/lang/Integer;Lcom/daudio/app/dipo/e/c;)[I\nR %s redraw(I)V\nR %s search()V\n'%(U,U,U,U,U,U))
once('R Lepp/Gate; ROUND','R Lcom/daudio/app/dipo/e/c; a(Lcom/daudio/app/dipo/e/c;)I\nR Lepp/KorTbt; far:I\nR Lepp/KorTbt; name:Ljava/lang/String;\nR Lepp/KorTbt; plain(I)[I\nR Lepp/KorTbt; turn(IIIIIIIILjava/lang/String;Ljava/lang/String;[I)[I\nR Lepp/KorTbt; busy:I\nR Lepp/KorTbt; seen(ILjava/lang/String;)V\nR Lepp/KorTbt; send(Landroid/content/Context;)V\nR Lepp/KorTbt; end(Landroid/content/Context;)V\nR Lepp/KorTbt; arrived(Landroid/content/Context;Lcom/hkmc/cluster/NavigationCluster;)V\nR Lcom/daudio/app/dipo/e/v; DT:[I\nR Lcom/daudio/app/dipo/e/v; angles(Lcom/daudio/app/dipo/e/v;)[I\nR Lcom/daudio/app/dipo/e/v; between(Lcom/daudio/app/dipo/e/v;)I\nR Lcom/daudio/app/dipo/e/v; DO:I\nR Lepp/KorTbt; between(I)V\nR Lepp/KorTbt; trip(I)V\nR Lepp/KorTbt; list(I)V\nR Lepp/KorTbt; fill:I\nR Lepp/KorTbt; unit(I)I\nR Lepp/KorTbt; frame(II)I\nR Lepp/Gate; ROUND')
once('A desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String; 7\n','A between(Lcom/daudio/app/dipo/e/v;)I 7\n.method static synthetic between(Lcom/daudio/app/dipo/e/v;)I\n    .registers 2\n\n    iget v0, p0, Lcom/daudio/app/dipo/e/v;->DO:I\n\n    return v0\n.end method\n'+'A angles(Lcom/daudio/app/dipo/e/v;)[I 7\n.method static synthetic angles(Lcom/daudio/app/dipo/e/v;)[I\n    .registers 2\n\n    iget-object v0, p0, Lcom/daudio/app/dipo/e/v;->DT:[I\n\n    return-object v0\n.end method\nA desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String; 7\n')
once('A clearRoute()V 58\n.method private clearRoute()V\n    .registers 12\n\n','A clearRoute()V 62\n.method private clearRoute()V\n    .registers 12\n\n    iget-object v0, p0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;\n\n    invoke-static {v0}, Lepp/KorTbt;->end(Landroid/content/Context;)V\n\n')
# 1.5.9.7: after the app's own clearing, the destination's flag where the guidance ended on the turn just before it
once('    invoke-direct {p0}, Lcom/daudio/app/dipo/e/u;->sendHudBlank()V\n\n    :clr_done\n','    invoke-direct {p0}, Lcom/daudio/app/dipo/e/u;->sendHudBlank()V\n\n    iget-object v0, p0, Lcom/daudio/app/dipo/e/u;->Ak:Lcom/hkmc/cluster/NavigationCluster;\n\n    iget-object v1, p0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;\n\n    invoke-static {v1, v0}, Lepp/KorTbt;->arrived(Landroid/content/Context;Lcom/hkmc/cluster/NavigationCluster;)V\n\n    :clr_done\n')
once('A clearRoute()V 62\n','A clearRoute()V 68\n')

# ---- 1.3.3.8: lanes, upcoming turns, junction picture
def redo(name,f):
    global t
    i=t.index('\nA '+name)+1; hd,_,rest=t[i:].partition('\n'); n=int(hd.rsplit(' ',1)[1]); ls=rest.split('\n'); body='\n'.join(ls[:n]); assert ls[n-1]=='.end method'
    b=f(body); assert b!=body
    t=t[:i]+hd.rsplit(' ',1)[0]+' %d\n'%(b.count('\n')+1)+b+rest[len(body):]
def one(b,o,n):
    assert b.count(o)==1,(b.count(o),o); return b.replace(o,n)
def lane(b):
    b=one(b,'    const/4 v1, 0x1\n\n    const/4 v2, 0x0\n\n    aput v1, v0, v2\n\n    const/4 v3, 0x0\n','    # -1: no status; the raw status goes to epp/KorLanes\n    const/4 v1, -0x1\n\n    const/4 v2, 0x0\n\n    aput v1, v0, v2\n\n    const/4 v3, 0x0\n')
    i=b.index('    # Status 0 is not a lane to take.'); j=b.index('    :one_ang\n')
    b=b[:i]+'    const/4 v5, 0x0\n\n    aput v4, v0, v5\n\n    goto :one_next\n\n'+b[j:]
    b=one(b,'    if-nez p0, :one_go\n\n    return-object v0\n','    if-nez p0, :one_go\n\n    goto :one_icons\n')
    i=b.index('    :one_icons\n')
    return b[:i]+'    :one_icons\n    const/4 v2, 0x0\n\n    aget v1, v0, v2\n\n    invoke-static {v1, v6, v7}, Lepp/KorLanes;->one(I[I[I)[I\n\n    move-result-object v0\n\n    return-object v0\n.end method'
redo('laneOne(',lane)
# 0.0.1 (approval 146): each lane is an item of its own and they add up over the items
redo('applyLanes(',lambda b:open(D+'/kor/applyLanes.smali',encoding='utf-8').read().rstrip('\n'))
def hud(b):
    b=one(b,'    :dhud_begin\n','    :dhud_begin\n    invoke-static {}, Lepp/KorTbt;->none()V\n\n')
    i=b.index('    :dhud_scan\n'); j=b.index('    :dhud_pack\n')
    b=b[:i]+I(':dhud_scan','const/4 v4, 0x1','invoke-static {v2, v3, v4, p3}, %s->ahead(Ljava/util/LinkedHashMap;[IILcom/daudio/app/dipo/e/c;)I'%U,'move-result v0','if-eqz v0, :dhud_pack','const/4 v4, 0x2','invoke-static {v2, v3, v4, p3}, %s->ahead(Ljava/util/LinkedHashMap;[IILcom/daudio/app/dipo/e/c;)I'%U)+b[j:]
    b=one(b,'    const/4 v4, 0x2\n\n    :dhud_count\n','    const/4 v4, 0x2\n\n    sget v5, Lepp/KorTbt;->third:I\n\n    if-eqz v5, :dhud_count\n\n    const/4 v4, 0x3\n\n    :dhud_count\n')
    return one(b,'    const/4 v4, 0x5\n\n    :dhud_copy\n','    sget v8, Lepp/KorTbt;->third:I\n\n    invoke-static {v8}, %s->hudIcon(I)I\n\n    move-result v8\n\n    int-to-byte v8, v8\n\n    const/4 v9, 0x4\n\n    aput-byte v8, v7, v9\n\n    const/4 v4, 0x5\n\n    :dhud_copy\n'%U)
redo('sendHud(I',hud)
# 1.6.6: hudIcon without the Android Auto roundabout bytes (0x67, 0x6A): the CarPlay path (aheadIcon) never makes them
def hudicon(b):
    i=b.index('    :hi_67\n'); j=b.index('    :hi_ac\n')
    return one(b[:i]+b[j:],'    if-ne p0, v0, :hi_67\n','    if-ne p0, v0, :hi_ac\n')
redo('hudIcon(I)I',hudicon)
def dist(b):
    i=b.index('    const/4 v4, 0x0\n\n    const/4 v5, 0x0\n\n    const/4 v6, 0x0\n'); j=b.index('    invoke-virtual/range {v0 .. v9}')
    return b[:i]+I('invoke-static {}, Lepp/KorTbt;->more()[I','move-result-object v9','const/4 v8, 0x0','aget v4, v9, v8','const/4 v8, 0x1','aget v5, v9, v8','const/4 v8, 0x2','aget v6, v9, v8','const/4 v8, 0x3','aget v7, v9, v8','const/4 v8, 0x4','aget v8, v9, v8','const/4 p1, 0x5','aget v9, v9, p1')+b[j:]
redo('sendHudDist(',dist)
# 0.0.2 (approval 160): the angle of the near picture that is up goes out as the compass of the sub-info frame, as the stock sends it
def trip(b):
    a=I('const/4 v8, 0x0','const/4 v9, -0x1'); z=I('const/4 v10, 0x0','invoke-virtual/range {v0 .. v10}, Lcom/hkmc/cluster/NavigationCluster;->updateTBTSubInfo(FIIIIIIFII)V')
    return one(b,a+z,I('invoke-static {}, Lepp/KorTbt;->compass()F','move-result v8','invoke-static {}, Lepp/KorTbt;->compassError()I','move-result v9')+z)
redo('sendTrip(',trip)
# 1.1.0 (approval 318): the car's distance unit through epp/KorTbt.carUnit, which asks the car's settings once in 5 s
def unit(v,c):
    def f(b):
        a=I('new-instance %s, Lcom/hkmc/usm/USMManager;'%v,'invoke-direct {%s, %s}, Lcom/hkmc/usm/USMManager;-><init>(Landroid/content/Context;)V'%(v,c),
            'invoke-virtual {%s}, Lcom/hkmc/usm/USMManager;->getDistanceSpeedUnit()I'%v)
        return one(b,a,I('invoke-static {%s}, Lepp/KorTbt;->carUnit(Landroid/content/Context;)I'%c))
    return f
redo('rawUnit(I)I',unit('v2','v1')); redo('sendTrip(',unit('v7','v6'))
ah=open(D+'/kor/ahead.smali').read().rstrip('\n')
i=t.index('\nA sendHud(I')+1; t=t[:i]+blk('ahead(Ljava/util/LinkedHashMap;[IILcom/daudio/app/dipo/e/c;)I',ah)+'\n'+t[i:]
once('R %s aheadIcon(IIII)I\n'%U,'R %s ahead(Ljava/util/LinkedHashMap;[IILcom/daudio/app/dipo/e/c;)I\nR %s aheadIcon(IIII)I\n'%(U,U))
# 1.2.2 (approvals 379 and 381): a rest area and the way into a tunnel, only passed by, are no turn: e/u.skip gives a() the guidance with the turn after them ahead
C='Lcom/daudio/app/dipo/e/c;'
sk=open(D+'/kor/skip.smali').read().rstrip('\n'); sg='skip(Ljava/lang/Integer;%s)%s'%(C,C)
i=t.index('\nA sendHud(I')+1; t=t[:i]+blk(sg,sk)+'\n'+t[i:]
mv='.method static moved(%sII)%s\n'%(C,C)+I('.registers 5','new-instance v0, %s'%C,'invoke-direct {v0, p0}, %s-><init>(%s)V'%(C,C),'const/4 v1, 0x1','new-array v1, v1, [I',
    'iput-object v1, v0, %s->bd:[I'%C,'iput p2, v0, %s->ba:I'%C,'const-string p2, ""','iput-object p2, v0, %s->bb:Ljava/lang/String;'%C,'const/4 p2, 0x0','aput p1, v1, p2','return-object v0').rstrip('\n')+'\n.end method'
once('A k(%s)Ljava/lang/String; 7\n'%C,blk('moved(%sII)%s'%(C,C),mv)+'\nA k(%s)Ljava/lang/String; 7\n'%C)
g_='invoke-direct {p0, p2}, %s->sendTrip(%s)V\n'%(U,C); assert t.count(g_)==1
i=t.index(g_); j=t.rindex('\nH ',0,i)+1; h=t[j:t.index('\n',j)]; y=h.split(' ')
t=t[:j]+' '.join(y[:-1]+[str(int(y[-1])+2)])+t[j+len(h):i]+g_+'invoke-direct {p0, p1, p2}, %s->%s\nmove-result-object p2\n'%(U,sg)+t[i+len(g_):]
once('R Lepp/KorTbt; far:I\n','R %s bb:Ljava/lang/String;\nR %s bd:[I\nR %s <init>(%s)V\nR %s moved(%sII)%s\nR %s %s\n'%(C,C,C,C,C,C,C,U,sg)+''.join('R Lepp/KorTbt; %s\n'%x for x in ('movedM:I','moved(I)I','row(IIIIILjava/lang/String;Ljava/lang/String;)Z','rowAt(II)I','rowDist(II)I','rows(I)V','rowsOff()V'))+'R Lepp/KorTbt; far:I\n')
# 1.5.9.10: the route's count of turns (e/c.be, "mRouteGuidanceManeuverCount"), for the next turns by their numbers (ahead)
once('A g(Lcom/daudio/app/dipo/e/c;)I 7\n','A count(Lcom/daudio/app/dipo/e/c;)I 7\n.method static synthetic count(Lcom/daudio/app/dipo/e/c;)I\n    .registers 2\n\n    iget v0, p0, Lcom/daudio/app/dipo/e/c;->be:I\n\n    return v0\n.end method\nA g(Lcom/daudio/app/dipo/e/c;)I 7\n')
once('R Lcom/daudio/app/dipo/e/c; e(Lcom/daudio/app/dipo/e/c;)[I\n','R Lcom/daudio/app/dipo/e/c; be:I\nR Lcom/daudio/app/dipo/e/c; count(Lcom/daudio/app/dipo/e/c;)I\nR Lcom/daudio/app/dipo/e/c; e(Lcom/daudio/app/dipo/e/c;)[I\n')
once('R Lepp/KorTbt; far:I\n','R Lepp/KorTbt; compass()F\nR Lepp/KorTbt; compassError()I\nR Lepp/KorTbt; shown(II)I\nR Lepp/KorTbt; unitOf(II)I\nR Lepp/KorLanes; begin()V\nR Lepp/KorLanes; end(I)V\nR Lepp/KorLanes; one(I[I[I)[I\nR Lepp/KorTbt; ahead(IIIIIIILjava/lang/String;Ljava/lang/String;)I\nR Lcom/hkmc/cluster/NavigationCluster; updateCluDataNew_14(IIIII)V\nR Lcom/hkmc/cluster/NavigationCluster; responseNaviAliveStatus(Z)V\nR Lcom/hkmc/cluster/NavigationCluster; updateOperationStatus(I)V\nR Lepp/KorTbt; junction(Lcom/hkmc/cluster/NavigationCluster;ZI)V\nR Lepp/KorTbt; more()[I\nR Lepp/KorTbt; none()V\nR Lepp/KorTbt; third:I\nR Lepp/KorTbt; far:I\n')

# 0.3.0 (approvals 195, 200): "guidance 1/0" as the phone's guidance starts (nR) and ends (nS), and what KorTbt kept goes also where nS leaves
# the cluster to the car's own guidance (eE) and returns before clearRoute
u_='iput-boolean %s, p0, Lcom/daudio/app/dipo/e/u;->mNavOn:Z\n'; g_='invoke-static {%s}, Lepp/KorTbt;->guiding(Z)V\n'
once('H 2 2 0 4 2c20e557772c1dd7 1\n'+u_%'v3','H 2 2 0 4 2c20e557772c1dd7 2\n'+u_%'v3'+g_%'v3')
once('H 1 1 0 3 b8a25ca83f4d5a29 2\nconst/4 v0, 0x0\n'+u_%'v0','H 1 1 0 3 b8a25ca83f4d5a29 3\nconst/4 v0, 0x0\n'+u_%'v0'+g_%'v0')
i=t.index('H 19 19 17 21 e2023e06dd94aaa0 8\n'); q=t[i:t.index(':nem_ns_clear\nH ',i)]; assert q.count('\n')==8 and q.endswith('if-eqz v2, :nem_ns_clear\nreturn-void\n'),q
t=t.replace(q,q.replace('aaa0 8\n','aaa0 10\n')[:-len('return-void\n')]+'iget-object v2, p0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;\ninvoke-static {v2}, Lepp/KorTbt;->left(Landroid/content/Context;)V\nreturn-void\n')
once('R Lepp/KorTbt; far:I\n','R Lepp/KorTbt; far:I\nR Lepp/KorTbt; guiding(Z)V\nR Lepp/KorTbt; left(Landroid/content/Context;)V\n')

# 0.3.1 (approval 223): with tbt=0 e/u.a returns before nR and nS: it tells the start and the end by the phone's state itself first, as they do: a start
# only within a session. A link that goes tells the end too (guiding says each once)
c_='Lcom/daudio/app/dipo/e/c;'
a_='invoke-static {}, Lepp/Gate;->tbt()Z\nmove-result v0\nif-nez v0, :epp_tbt_on\n'
b_='instance-of v0, p2, '+c_+'\nif-eqz v0, :epp_off\nmove-object v0, p2\ncheck-cast v0, '+c_+'\ninvoke-static {v0}, '+c_+'->a('+c_+')I\nmove-result v0\nif-eqz v0, :epp_none\n'\
 'iget-boolean v0, p0, Lcom/daudio/app/dipo/e/u;->mSess:Z\nif-eqz v0, :epp_off\nconst/4 v0, 0x1\ngoto :epp_say\n:epp_none\nconst/4 v0, 0x0\n:epp_say\n'+g_%'v0'+':epp_off\n'
once('H 1 1 0 3 2b4d0f525ace41fe 5\n'+a_,'H 1 1 0 3 2b4d0f525ace41fe %d\n'%(5+b_.count('\n'))+a_+b_)
once('H 2 2 0 4 fbe8545b32dcf240 4\n','H 2 2 0 4 fbe8545b32dcf240 5\n'); once('->nS()V\n:disc_out\n','->nS()V\n:disc_out\ninvoke-static {}, Lepp/KorTbt;->gone()V\n')

# 1.0.0 (approval 272): where the app asks the phone for its guidance (e/b.M, turnByTurn went on; projection.turn-by-turn took its nR out there): KorTbt.asks
once('H 27 28 25 30 e9e756320bbfaeae 0\n','H 27 28 25 30 e9e756320bbfaeae 1\ninvoke-static {}, Lepp/KorTbt;->asks()V\n')
once('R Lepp/KorTbt; guiding(Z)V\n','R Lepp/KorTbt; asks()V\nR Lepp/KorTbt; gone()V\nR Lepp/KorTbt; guiding(Z)V\nR Lepp/KorTbt; kind(III)I\nR Lepp/KorTbt; carUnit(Landroid/content/Context;)I\nR Lepp/KorTbt; searching(Landroid/content/Context;Lcom/hkmc/cluster/NavigationCluster;Z)V\n')
# 1.0.0 (approval 271): a turn without a kind but with an angle, at a plain junction
redo('aheadIcon(IIII)I',lambda b:one(b,'    .registers 6\n\n','    .registers 6\n\n    invoke-static {p0, p2, p3}, Lepp/KorTbt;->kind(III)I\n\n    move-result p0\n\n'))

# ---- the road's name on its way to the cluster: one more hunk in a(Integer, Object), before the instruction 1003 that hands the name to
# updateTPCrossroadName. Its number and the hash of the instructions around it are the K7's stock app's (V039), as NEMESIS's porter counts them
i,hh=1003,'6dc75e3d6f22832f'
q=t.index('H 1098 1098 '); w=t.rindex('\nH ',0,q)+1
prev=int(t[w:].split(' ')[1]); assert prev<i-2<1096,(prev,i)
m_=t.rindex('\nM ',0,q)+1; line=t[m_:t.index('\n',m_)]; y=line.split(' '); assert y[3]=='21',y
t=t[:q]+'H %d %d %d %d %s 2\ninvoke-static {v0}, Lepp/KorLanes;->say(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object v0\n'%(i,i,i-2,i+2,hh)+t[q:]
t=t[:m_]+' '.join(y[:3]+['22'])+t[m_+len(line):]
once('R Lepp/KorLanes; end(I)V\n','R Lepp/KorLanes; end(I)V\nR Lepp/KorLanes; say(Ljava/lang/String;)Ljava/lang/String;\n')
# ---- the calls into epp/KorOne from the iAP2 listener (e/a.connected, e/a.disconnected): only the registered phone on wireless CarPlay (approval 91; 1.2.0,
# approval 366) and, with each link, KorTbt.ready (approval 287). ../one.delta holds them, their references and those of epp/KorTbt as NEMESIS's porter
# writes them (Fp.delta) for the K7's stock app (V039). projection.carplay-aa and Button Mapper edit neither method
o=open(D+'/one.delta',encoding='utf-8',newline='').read(); assert '\r' not in o
j=o.index('\nD ')+1; ea=o[:j]; refs=o[j:].rstrip('\n').split('\n')
assert ea.startswith('C Lcom/daudio/app/dipo/e/a;\n') and ea.endswith('\nE\n') and ea.count('\nC ')==0 and 'korSong' not in o and 'C Lcom/daudio/app/dipo/e/a;' not in t
t=ea+t
have=set(t.split('\n')); d=[x for x in refs if x.startswith('D ') and x not in have]; r=[x for x in refs if x.startswith('R ') and x not in have]
assert len(d)+len(r)<=len(refs) and all(x[:2] in ('D ','R ') for x in refs)
i=t.index('\nD ')+1; j=t.index('\nR ',i)+1; assert '\nD ' not in t[j:]
# one.delta is not made by this build: every member the classes epp/KorOne* use of each other and of the app must be among its references
for f in sorted(glob.glob(D+'/kor/smali/epp/KorOne*.smali')):
    for c,m in re.findall(r'(L(?:epp/KorOne[A-Za-z$0-9]*|com/daudio/[^;]+);)->(\S+)',open(f,encoding='utf-8').read()): assert 'R %s %s'%(c,m) in refs,(f,c,m)
t=t[:i]+''.join(x+'\n' for x in d)+t[i:j]+''.join(x+'\n' for x in r)+t[j:]
open(P,'w',encoding='utf-8',newline='').write(t)
