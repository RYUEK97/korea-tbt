/* Korea TBT, AGPL-3.0, written for it. 1.2.0 (approval 357), the V040 engine f85b0704... of the DN8 only: what differs from the K7's, and the checks
 * that what it gives is what we take it for. On the K7's engine both functions do what the lines they stand for did. */
static u32 roads_ok,roads_beside,roads_bad;static int roads_last;
static void *component_info(void **vt,void *component) {
 void *(*info)(void *)=(void *(*)(void *))vt[0x20/sizeof(void *)];
 if(engine_v040) {
  /* the K7's component has CPositionInfoManager::GetPositionInfo there: the same name must stand there here too */
  static void *want;static u64 bound;
  if(bound!=engine_ranges[0]){want=resolve("_ZN20CPositionInfoManager15GetPositionInfoEv");bound=engine_ranges[0];}
  if(!want || (void *)(uptr)info!=want)return 0;
 }
 return info(component);
}
/* the roads of a junction, made from the junction's own list as the K7's Spawn makes them (parcel, link, +0x40 begins here, +0x4d bit 0 may be
 * entered): used where the V040's Spawn does not answer so. Without the two getters every road may be entered. */
struct made_api { u32 (*pass_code)(void *,int); u32 (*attrib)(void *,u16); };
static struct made_api made_fn;static u64 made_bound;
static u64 made_rows[8*0x58/8];
static int roads_made(struct api *a,void *node,u64 node_id,u64 link,u32 n,u64 map) {
 struct geometry_api *g=&road_geometry;
 if(made_bound!=engine_ranges[0]) {
  *(void **)(&made_fn.pass_code)=resolve("_ZN11CEntityNode14GetConPassCodeEi");
  *(void **)(&made_fn.attrib)=resolve("_ZN11CEntityLink9GetAttribEt");
  made_bound=engine_ranges[0];
 }
 int from=0;
 for(u32 i=0;i<n;i++)if(g->node_link(node,(int)i)==link){from=(int)i;break;}
 u32 code=made_fn.pass_code?made_fn.pass_code(node,from):0;
 zero(made_rows,sizeof(made_rows));
 for(u32 i=0;i<n;i++,code>>=2) {
  u8 *entry=(u8 *)made_rows+i*0x58;u64 id=g->node_link(node,(int)i);
  union storage allocator,road;zero(&allocator,sizeof(allocator));zero(&road,sizeof(road));
  a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&road,&allocator);
  int ok=a->initialize(&road,map,id,0)==0;
  if(ok) {
   *(u64 *)entry=map;*(u64 *)(entry+8)=id;
   u8 begins=g->node_id(&road,0)==node_id,pass=1;
   if(made_fn.pass_code && (code&3)==2)pass=0;
   else if(made_fn.attrib) {
    u32 forth=made_fn.attrib(&road,0x12),back=made_fn.attrib(&road,0x11);
    if(!forth && !back)pass=0;
    else if(!(forth && back))pass=forth?g->node_id(&road,1)!=node_id:!begins;
   }
   entry[0x40]=begins;entry[0x4d]=pass;
  }
  a->entity_dtor(&road);
  if(!ok)return -1;
 }
 return 0;
}
/* CEntityLink::Spawn; the V040's takes one bool more (0 here: its meaning is not known). There the answer must be, road by road, what the
 * junction itself lists (CEntityNode, the same functions as the K7's), as Spawn makes it from that list. Where it is not, that list is taken.
 * edges stays the engine's (the caller lets it go), view is what to read. -1: the engine found none. */
#define FULL 100
static u32 roads_had,roads_want;
static int roads_at(struct api *a,void *entity,struct array *edges,struct array *view,u64 parcel,u64 link,u32 direction) {
 /* after three answers that were not as listed the engine's is not asked for any more */
 int asked=roads_bad<3,status=asked?a->spawn(entity,edges,(u8)direction,0):0;
 *view=*edges;
 if(!engine_v040)return status==-1?-1:0;
 struct geometry_api *g=&road_geometry;
 int bad=0;
 union storage allocator,node;zero(&allocator,sizeof(allocator));zero(&node,sizeof(node));
 a->allocator_ctor(&allocator,a->allocator_default());g->node_ctor(&node,&allocator);
 u64 id=g->node_id(entity,(u8)direction);
 if(id==~(u64)0 || g->node_init(&node,parcel,id,0,0)!=0)bad=2;
 else if(g->node_adjacent(&node)) {
  /* the junction is at the edge of the map's square: one road, of the next square */
  if(!asked)bad=3;
  else if(edges->count>1 || (edges->count && !edges->items))bad=3;
  else if(edges->count==1 && *(u64 *)edges->items==parcel && *(u64 *)((u8 *)edges->items+8)==link)bad=4;
  else roads_beside++;
 } else {
  u32 n=g->node_count(&node);u64 map=g->node_map(&node);int own=0;
  if(n<1 || n>8 || map==~(u64)0)bad=9;
  else {
   if(!asked)bad=13;
   else if(status==-1)bad=10;
   else if(edges->count!=n || !edges->items)bad=5;
   for(u32 i=0;!bad && i<n;i++) {
    u8 *entry=(u8 *)edges->items+i*0x58;
    if(*(u64 *)entry!=map || *(u64 *)(entry+8)!=g->node_link(&node,(int)i))bad=6;
    else if(entry[0x40]>1)bad=7;
    if(*(u64 *)entry==parcel && *(u64 *)(entry+8)==link)own=1;
   }
   if(!bad && !own)bad=8;
   /* the first ones to the last bit we use: where each road begins, and whether it may be entered */
   if(!bad && roads_ok<FULL) {
    if(roads_made(a,&node,id,link,n,map)!=0)bad=14;
    for(u32 i=0;!bad && i<n;i++) {
     u8 *entry=(u8 *)edges->items+i*0x58,*made=(u8 *)made_rows+i*0x58;
     if(entry[0x40]!=made[0x40])bad=11;else if((entry[0x4d]&1)!=made[0x4d])bad=12;
    }
   }
   if(!bad)roads_ok++;
   else {
    if(asked){roads_had=edges->count;roads_want=n;roads_bad++;roads_last=bad;}
    if(roads_made(a,&node,id,link,n,map)==0){view->items=made_rows;view->count=n;bad=0;}
   }
  }
 }
 g->node_dtor(&node);
 if(bad){if(asked && (bad==3||bad==4)){roads_bad++;roads_last=bad;}return -60-bad*100;}
 return 0;
}
/* {status, 1 the V040's engine, Spawn where the car's record has it}: names looked up only, nothing of the engine runs */
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_begin(JNIEnv *env,jclass cls,jlongArray ranges) {
 (void)cls;
 jlong out[3];zero(out,sizeof(out));out[0]=-23;
 engine_range_count=0;
 jsize size=ranges?(*env)->GetArrayLength(env,ranges):0;
 if(size>0 && size<=32 && (size&1)==0) {
  jlong input[32];(*env)->GetLongArrayRegion(env,ranges,0,size,input);
  if((*env)->ExceptionCheck(env))return 0;
  int valid=1;
  for(jsize i=0;i<size;i+=2) {
   if(input[i]<=0 || input[i+1]<=input[i] || (u64)input[i+1]>0x100000000ULL)valid=0;
   engine_ranges[i]=(u64)input[i];engine_ranges[i+1]=(u64)input[i+1];
  }
  if(valid){engine_range_count=(u32)size;out[0]=road_bind();}
 }
 if(out[0]==0){out[1]=engine_v040;out[2]=(u64)(uptr)*(void **)(&road_api.spawn)==(u64)engine_bias+0x2715175;}
 if(out[0]==0 && !(out[1] && out[2]))out[0]=-64;
 if(out[0]!=0)engine_range_count=0;
 jlongArray result=(*env)->NewLongArray(env,3);
 if(result)(*env)->SetLongArrayRegion(env,result,0,3,out);
 return result;
}
/* {junctions whose roads were as they must be, at a square's edge, not so (the junction's own list taken), how the last one was not, its roads, the junction's} */
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_checks(JNIEnv *env,jclass cls) {
 (void)cls;
 jlong out[6]={roads_ok,roads_beside,roads_bad,roads_last,roads_had,roads_want};
 jlongArray result=(*env)->NewLongArray(env,6);
 if(result)(*env)->SetLongArrayRegion(env,result,0,6,out);
 return result;
}
