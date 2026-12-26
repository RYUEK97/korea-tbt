import os,re
W=os.environ['HMGAPI']+'/mods/wireless-carplay-aa/src/hmgapi/mods/wireless/dipo/'
fit=open(W+'CpTurnsFit.java',encoding='utf-8').read(); st=open(W+'StockTbt.java',encoding='utf-8').read()
def grab(src,sig):
    m=re.search(r'\n    static '+re.escape(sig)+r'\(',src); assert m,sig
    i=src.index('{',m.start()); d=0; j=i
    while 1:
        d+=src[j]=='{'; d-=src[j]=='}'
        if d==0: return src[m.start():j+1]
        j+=1
def ndisp():
    i=fit.index('static int[] nearDisplay(int type, int side, int junction, int exit, int icon, boolean exitKnown)'); return grab('\n    '+fit[i:],'int[] nearDisplay')
S=''.join(grab(st,x) for x in('int streetBit','int slotOf','int roundaboutClock','int[] roundaboutNear','int roundaboutFar','int roundaboutExitFar','int forkFar','int onRampFar','int[] roundaboutExitNear','int[] forkNear','int[] onRampNear','boolean has','boolean toll'))
S+=re.search(r'\n    static final int NEAR_TURN = 13.*?;',st)[0]
for n in('SIDE_NONE = 0','D_GENERAL','TOLL = ','ARRIVED = '): S+=re.search(r'\n    static final int '+n+r'.*?;',st)[0]
for n in('UNDERPASS_WORDS','FACILITY_NOT_WORDS','TOLL_WORDS','TOLL_NOT_WORDS'): S+=re.search(r'\n    static final String\[\] '+n+r'.*?;',st,re.S)[0]
F=ndisp()+''.join(grab(fit,x) for x in('int exitBit','int sideBits','int exitSlot','int rampSide','boolean fork','boolean expressway','boolean roundabout'))
# rampSide has two overloads; keep the (int,int) one
i=fit.index('static int rampSide(int exit, int side)'); F=F.replace(grab(fit,'int rampSide'),grab('\n    '+fit[i:],'int rampSide'))
F=F.replace('StockTbt.facilityNear(side, text)','facilityNear(side, text)').replace('StockTbt.','')
F=F.replace('NO_ICON','8').replace('NEAR_UTURN','31').replace('NEAR_EXIT_LEFT','18').replace('NEAR_EXIT_RIGHT','17').replace('Integer.numberOfTrailingZeros(','tz(')
strip=lambda s:re.sub(r'\n\s*\n+','\n',re.sub(r'//[^\n]*','',re.sub(r'/\*.*?\*/','',s,flags=re.S)))
open('src/epp/KorTbt.java','w',encoding='utf-8').write(open('head.java',encoding='utf-8').read()+strip(S+F)+'\n}\n')
