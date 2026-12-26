import base64,hashlib
b=open('native/build/libeppmap.so','rb').read(); s=base64.b64encode(b).decode()
p=[s[i:i+4000] for i in range(0,len(s),4000)]
open('src/epp/MapBlob.java','w').write('package epp;\n\n/** map/native built by map/native/build.sh, as text, so that the package needs no file of its own for it. Made by blob.py. */\nfinal class MapBlob {\n    static final String SHA256 = "%s";\n\n    private MapBlob() {}\n\n    static String data() {\n        StringBuilder s = new StringBuilder(%d);\n%s        return s.toString();\n    }\n}\n'%(hashlib.sha256(b).hexdigest(),len(s),''.join('        s.append("%s");\n'%x for x in p)))
