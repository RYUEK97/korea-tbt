/* From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0). See NOTICE.md. Changed 2026-12: what nothing here reads (which name was missing) is taken out. */
/* Android LP32 RTLD_DEFAULT ABI. No dlopen: only inspect loaded symbols.
 * Every pointer must belong to the already hash-verified stock engine path.
 */
struct stock_dl_info { const char *file; void *base; const char *name; void *address; };
extern void *dlsym(void *,const char *);
extern int dladdr(const void *,struct stock_dl_info *);
static int resolve_status;
static uptr engine_bias;
/* 1.2.0 (approval 357): 1 for the V040 engine f85b0704..., by where NewComponent lies in it; the places are EngineDiff's of the car's own record. */
/* engine_v040: map_jni.c */
static u64 engine_ranges[32];
static u32 engine_range_count;
static int stock_same_string(const char *a,const char *b) {
 if(!a||!b)return 0;while(*a && *a==*b){a++;b++;}return *a==*b;
}
static void *resolve(const char *name) {
 void *p=dlsym((void *)(uptr)0xffffffffu,name);
 /* Only this exact SHA-pinned weak template symbol has a fixed-offset fallback.
  * Anchor is a global symbol from the same owner-checked engine, never a map guess. */
 if(!p && engine_bias && stock_same_string(name,"_ZN6mArrayI13stConnectLinkE5clearEv")) {
  p=(void *)(engine_bias+(engine_v040?(uptr)0x24aa36d:(uptr)0x246a76d));
 }
 if(!p && engine_bias && stock_same_string(name,"_ZN6mArrayI9mLonLat_tIiEE5clearEv"))
  p=(void *)(engine_bias+(engine_v040?(uptr)0x2252571:(uptr)0x22138e1));
 if(!p && engine_bias && stock_same_string(name,"_ZN6mArrayI13stRgGuideListE5clearEv"))
  p=(void *)(engine_bias+(engine_v040?(uptr)0x254c5f1:(uptr)0x250c8e9));
 if(!p){resolve_status=-21;return 0;}
 struct stock_dl_info info;zero(&info,sizeof(info));
 u64 address=(u64)(uptr)p & ~(u64)1;
 int mapped=0;
 for(u32 i=0;i<engine_range_count;i+=2)
  if(address>=engine_ranges[i] && address<engine_ranges[i+1])mapped=1;
 if(!dladdr(p,&info) || !mapped ||
    !(stock_same_string(info.file,"/data/data/com.mnsoft.navi/BIN/libExSLNavi.so") ||
      stock_same_string(info.file,"libExSLNavi.so"))) {
  resolve_status=-22;return 0;
 }
 if(stock_same_string(name,"_ZN17CLifecycleManager12NewComponentEt")) {
  uptr pointer=(uptr)p;
  if(pointer>=(uptr)0x24513dd && ((pointer-(uptr)0x24513dd)&4095)==0)
   engine_bias=pointer-(uptr)0x24513dd;
  if(pointer>=(uptr)0x249106d && ((pointer-(uptr)0x249106d)&4095)==0) {
   engine_bias=pointer-(uptr)0x249106d;engine_v040=1;
  }
 }
 return p;
}
