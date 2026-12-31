/* The stock navigation's own guidance codes of a junction (Korea TBT, AGPL-3.0, written for it). Read-only, exact engine only.
 * The call order and the 0x200-byte record are those of the engine's CheckConditionArrowTypeFork; nothing is routed or drawn. */
#define ROAD_POINTS 256
#define ROAD_OUTS 16
#define ROAD_RECORDS 24
#define ROAD_HEAD 11
struct guide_api {
 u64 (*guide_id)(void *,u8);
 void (*guide_ctor)(void *,const void *);void (*guide_dtor)(void *);
 int (*guide_init)(void *,struct array *,u64,u64);
 void (*guides_clear)(struct array *);
 u32 (*product)(void);
 u32 (*link_pos)(void *,u8);u32 (*link_len)(void *,u8);
 int (*guide_load)(void *,void *,void *,u64,struct array *,u32);void *(*rendering)(void *);
 u32 (*kind[6])(void *);
 void *(*lane_list)(void *);
};
static struct api road_api;
static struct geometry_api road_geometry;
static struct guide_api road_guide;
static u64 road_bound;
static int guide_bind(struct guide_api *g,resolver find) {
 zero(g,sizeof(*g));
 *(void **)(&g->guide_id)=find("_ZN11CEntityLink10GetGuideIdEb");
 *(void **)(&g->guide_ctor)=find("_ZN12CEntityGuideC2ERK16mEntityAllocator");
 *(void **)(&g->guide_dtor)=find("_ZN12CEntityGuideD2Ev");
 *(void **)(&g->guide_init)=find("_ZN12CEntityGuide10InitializeEP6mArrayI13stRgGuideListEyy");
 *(void **)(&g->guides_clear)=find("_ZN6mArrayI13stRgGuideListE5clearEv");
 *(void **)(&g->product)=find("_ZN11CNaviConfig14GetProductTypeEv");
 *(void **)(&g->link_pos)=find("_ZN16CVehiclePosition10GetLinkPosEb");
 *(void **)(&g->link_len)=find("_ZN16CVehiclePosition10GetLinkLenEb");
 /* only for the enlarged picture: without them the rest still works */
 *(void **)(&g->guide_load)=find("_ZN12CEntityGuide10InitializeEP11CEntityLinkS1_yP6mArrayI13stRgGuideListEh");
 *(void **)(&g->rendering)=find("_ZN12CEntityGuide12GetRenderingEv");
 /* only for the record: what kind of road the stock takes its distances from */
 *(void **)(&g->kind[0])=find("_ZN11CEntityLink11GetRoadTypeEv");
 *(void **)(&g->kind[1])=find("_ZN11CEntityLink8GetClassEv");
 *(void **)(&g->kind[2])=find("_ZN11CEntityLink7GetRankEv");
 *(void **)(&g->kind[3])=find("_ZN11CEntityLink16GetSpeedCategoryEv");
 *(void **)(&g->kind[4])=find("_ZN11CEntityLink12GetLaneCountEv");
 /* 1.5.9.11: the link type (main carriageway 0..2, slip roads 3, 5, 7): the stock's 500 m rule needs it beside the road type */
 *(void **)(&g->kind[5])=find("_ZN11CEntityLink7GetTypeEv");
 /* 1.6.3 test: the lanes the loader gives for going from one road onto the next (CRGILSList::CheckVariableGuideDistForLane reads them) */
 *(void **)(&g->lane_list)=find("_ZN12CEntityGuide11GetLaneListEv");
 return g->link_pos && g->link_len && g->guide_id && g->guide_ctor && g->guide_dtor && g->guide_init && g->guides_clear && g->product?0:-1;
}
/* dlsym and dladdr are slow on this Android: bind once for the engine that is mapped */
static int road_bind(void) {
 if(road_bound && road_bound==engine_ranges[0])return 0;
 road_bound=0;resolve_status=0;engine_bias=0;
 int status=stock_graph_bind(&road_api,resolve);
 if(!status)status=stock_geometry_bind(&road_geometry,resolve);
 if(!status)status=guide_bind(&road_guide,resolve);
 if(status)return resolve_status?resolve_status:status;
 road_bound=engine_ranges[0];return 0;
}
/* out: {1, status, length, points, points given, over, under, guide status, roads out, records, map kind},
 * points as x<<32|y, {parcel, link} of each road out at the end in this direction,
 * six for each record: its bytes 0x1f0..0x1ff, then {link, parcel} of its first two roads */
static int road_read(u64 parcel,u64 link,u32 direction,jlong *out) {
 struct api *a=&road_api;struct geometry_api *g=&road_geometry;struct guide_api *q=&road_guide;
 union storage allocator,entity,guide;
 zero(&allocator,sizeof(allocator));zero(&entity,sizeof(entity));zero(&guide,sizeof(guide));
 out[0]=1;out[1]=-5;int n=ROAD_HEAD;
 a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&entity,&allocator);
 if(a->initialize(&entity,parcel,link,0)!=0){a->entity_dtor(&entity);return n;}
 out[2]=g->length(&entity);out[5]=a->overpass(&entity);out[6]=a->underpass(&entity);out[10]=q->product();
 struct array points;zero(&points,sizeof(points));points.grow=16;points.module=0x2100;
 int status=g->position(&entity,&points);
 if(status || !points.items || points.count<2 || points.count>8192)out[1]=-31;
 else {
  struct point_i32 *p=(struct point_i32 *)points.items;
  u32 step=1,skip=0;while(step*(ROAD_POINTS-2)<points.count)step++;
  for(u32 i=0;i<points.count;i++,skip=skip+1==step?0:skip+1)
   if(!skip || i==points.count-1)out[n++]=(jlong)(((u64)(u32)p[i].x<<32)|(u32)p[i].y);
  out[3]=points.count;out[4]=n-ROAD_HEAD;out[1]=0;
 }
 g->points_clear(&points);
 if(out[1]){a->entity_dtor(&entity);return ROAD_HEAD;}
 struct array edges;zero(&edges,sizeof(edges));edges.grow=16;edges.module=0x2100;
 struct array view;
 int spawned=roads_at(a,&entity,&edges,&view,parcel,link,direction);
 if((spawned==0 || spawned==-1) && view.count<=ROAD_OUTS && (view.items||!view.count)) {
  for(u32 i=0;i<view.count;i++) {
   u8 *entry=(u8 *)view.items+i*0x58;
   out[n++]=(jlong)*(u64 *)(entry+0);out[n++]=(jlong)*(u64 *)(entry+8);
  }
  out[8]=view.count;
 }
 a->array_clear(&edges);
 u64 id=q->guide_id(&entity,(u8)direction);
 out[7]=-1;
 if(id!=~(u64)0 && id!=0xffffffffULL) {
  struct array list;zero(&list,sizeof(list));list.grow=16;list.module=0x9550;
  q->guide_ctor(&guide,&allocator);
  out[7]=q->guide_init(&guide,&list,parcel,id);
  if(out[7]==0 && list.items && list.count<=64)
   for(u32 i=0;i<list.count && out[9]<ROAD_RECORDS;i++) {
    u8 *r=(u8 *)list.items+i*0x200;
    if(r[0x1f1]!=1 || !r[0x1f0])continue;
    out[n++]=(jlong)*(u64 *)(r+0x1f0);out[n++]=(jlong)*(u64 *)(r+0x1f8);
    for(u32 j=0;j<2;j++){out[n++]=j<r[0x1f0]?(jlong)*(u64 *)(r+8*j):-1;out[n++]=j<r[0x1f0]?(jlong)*(u64 *)(r+0xf8+8*j):-1;}
    out[9]++;
   }
  q->guide_dtor(&guide);q->guides_clear(&list);
 }
 a->entity_dtor(&entity);return n;
}
/* {status, parcel, link, direction, metres along the link, its length}: where the engine itself has the car.
 * The two last calls as in Open-HMG/hmgapi-wireless-cp-aa, native/navigraph (AGPL-3.0). */
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_place(JNIEnv *env,jclass cls) {
 (void)cls;
 jlong out[6];zero(out,sizeof(out));
 if(engine_range_count==0)out[0]=-32;else out[0]=road_bind();
 if(out[0]==0) {
  struct api *a=&road_api;
  union storage position;zero(&position,sizeof(position));
  a->position_ctor(&position);
  void *component=a->component_new(0x7200);
  if(!component)out[0]=-2;
  else {
   void **vt=*(void ***)component;
   void *info=component_info(vt,component);
   if(!info)out[0]=-3;
   else {
    a->display_position(info,&position,0);
    u64 parcel=a->parcel(&position),link=a->link(&position);
    if(parcel==~(u64)0 || link==~(u64)0)out[0]=-4;
    else {
     out[1]=(jlong)parcel;out[2]=(jlong)link;out[3]=a->direction(&position);
     out[4]=road_guide.link_pos(&position,0);out[5]=road_guide.link_len(&position,0);
    }
   }
   a->component_delete(0x7200,component);
  }
  a->position_dtor(&position);
 }
 int n=out[0]==0?6:1;
 jlongArray result=(*env)->NewLongArray(env,n);
 if(result)(*env)->SetLongArrayRegion(env,result,0,n,out);
 return result;
}
/* 1.7.1 (approvals 60, 62), for the record only: {status, matched lon, matched lat, raw lon, raw lat, raw speed}. The coordinates are
 * the engine's mLonLat_t<int> (1/360000 degree, ExSLUtility::convertMMS8ToLonLat). Matched: GetDisplayPosition, the place the engine
 * draws on its road (as place()). Raw: GetRawPosition, the receiver's position before the map; its stPosition +0x0A (CVehiclePosition
 * +0x0E) is the speed in 0.1 km/h that CPositionInfo::MakeGuidancePosition rounds for the stock's guidance (SetSpeed). Both read by
 * CVehiclePosition::GetPosition (the 12-byte stPosition at +4). Bound apart from the lookups: without these two the rest goes on. */
struct where_api { void (*raw_position)(void *,void *); void (*get_position)(void *,void *); };
static struct where_api where_fn;
static u64 where_bound;
struct st_position { int lon,lat; unsigned short head,speed; };
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_where(JNIEnv *env,jclass cls) {
 (void)cls;
 jlong out[6];zero(out,sizeof(out));
 if(engine_range_count==0)out[0]=-32;else out[0]=road_bind();
 if(out[0]==0 && where_bound!=engine_ranges[0]) {
  *(void **)(&where_fn.raw_position)=resolve("_ZN13CPositionInfo14GetRawPositionER16CVehiclePosition");
  *(void **)(&where_fn.get_position)=resolve("_ZN16CVehiclePosition11GetPositionEv");
  where_bound=engine_ranges[0]; /* once for the engine mapped: dlsym is slow here */
 }
 if(out[0]==0 && !(where_fn.raw_position && where_fn.get_position))out[0]=-40;
 if(out[0]==0) {
  struct api *a=&road_api;
  union storage matched,raw;zero(&matched,sizeof(matched));zero(&raw,sizeof(raw));
  a->position_ctor(&matched);a->position_ctor(&raw);
  void *component=a->component_new(0x7200);
  if(!component)out[0]=-2;
  else {
   void **vt=*(void ***)component;
   void *info=component_info(vt,component);
   if(!info)out[0]=-3;
   else {
    struct st_position p;
    a->display_position(info,&matched,0);
    zero(&p,sizeof(p));where_fn.get_position(&p,&matched);out[1]=p.lon;out[2]=p.lat;
    where_fn.raw_position(info,&raw);
    zero(&p,sizeof(p));where_fn.get_position(&p,&raw);out[3]=p.lon;out[4]=p.lat;out[5]=p.speed;
   }
   a->component_delete(0x7200,component);
  }
  a->position_dtor(&raw);a->position_dtor(&matched);
 }
 int n=out[0]==0?6:1;
 jlongArray result=(*env)->NewLongArray(env,n);
 if(result)(*env)->SetLongArrayRegion(env,result,0,n,out);
 return result;
}
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_road(JNIEnv *env,jclass cls,jlong parcel,jlong link,jint direction) {
 (void)cls;
 jlong out[ROAD_HEAD+ROAD_POINTS+2*ROAD_OUTS+6*ROAD_RECORDS];zero(out,sizeof(out));
 int n=ROAD_HEAD;out[0]=1;
 if(engine_range_count==0 || parcel==-1 || link==-1 || direction<0 || direction>1)out[1]=-32;
 else {
  int status=road_bind();
  if(status)out[1]=status;else n=road_read((u64)parcel,(u64)link,(u32)direction,out);
 }
 jlongArray result=(*env)->NewLongArray(env,n);
 if(result)(*env)->SetLongArrayRegion(env,result,0,n,out);
 return result;
}
/* The enlarged junction picture of going from one road to another, as the stock sends it to the cluster (CLU_PE_14): out = {status, kind, road
 * picture, arrow picture, records}. A junction's list has a record of type 3 for it; the engine's own loader (CHafkParcel::GetGuide, the call
 * of CRGItemGenerator::CheckRotaryExitGuidance) is given that one record and fills stRgRendering: pictures at 0x18 and 0x1c, kind at 0x58,
 * 11 for a pattern picture, the only one the stock sends (CLUSTER::Turn::CInformation::IsILSGuide). */
static int picture_read(u64 parcel,u64 link,u32 direction,u64 to_parcel,u64 to_link,jlong *out) {
 struct api *a=&road_api;struct guide_api *q=&road_guide;
 if(!q->guide_load || !q->rendering)return -40;
 union storage allocator,from,to,guide;
 zero(&allocator,sizeof(allocator));zero(&from,sizeof(from));zero(&to,sizeof(to));zero(&guide,sizeof(guide));
 int status=-5;
 a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&from,&allocator);a->entity_ctor(&to,&allocator);
 if(a->initialize(&from,parcel,link,0)==0 && a->initialize(&to,to_parcel,to_link,0)==0) {
  u64 id=q->guide_id(&from,(u8)direction);
  status=-41;
  if(id!=~(u64)0 && id!=0xffffffffULL) {
   struct array list;zero(&list,sizeof(list));list.grow=16;list.module=0x9550;
   q->guide_ctor(&guide,&allocator);
   status=-42;
   if(q->guide_init(&guide,&list,parcel,id)==0 && list.items && list.count<=64) {
    int best=-1,same=0;u8 *items=(u8 *)list.items;u32 count=list.count;
    for(u32 i=0;i<count;i++) {
     u8 *r=items+i*0x200;
     if(r[0x1f1]!=3 || !r[0x1f0])continue;
     out[4]++;
     if(*(u64 *)r!=to_link)continue;
     /* the shortest way on that begins with this road; two alike cannot be told apart */
     if(best<0 || r[0x1f0]<items[best*0x200+0x1f0]){best=(int)i;same=1;}
     else if(r[0x1f0]==items[best*0x200+0x1f0])same++;
    }
    status=best<0?-43:same>1?-44:-45;
    if(status==-45) {
     for(u32 i=0;best>0 && i<0x200;i++)items[i]=items[best*0x200+i];
     list.count=1;
     int loaded=q->guide_load(&guide,&from,&to,id,&list,direction);
     list.count=count;
     u8 *r=loaded==0?(u8 *)q->rendering(&guide):0;
     if(r){out[1]=*(u32 *)(r+0x58);out[2]=*(u32 *)(r+0x18);out[3]=*(u32 *)(r+0x1c);status=0;}
    }
   }
   q->guide_dtor(&guide);q->guides_clear(&list);
  }
 }
 a->entity_dtor(&to);a->entity_dtor(&from);
 return status;
}
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_picture(JNIEnv *env,jclass cls,jlong parcel,jlong link,jint direction,jlong to_parcel,jlong to_link) {
 (void)cls;
 jlong out[5];zero(out,sizeof(out));
 if(engine_range_count==0 || parcel==-1 || link==-1 || to_parcel==-1 || to_link==-1 || direction<0 || direction>1)out[0]=-32;
 else {
  out[0]=road_bind();
  if(out[0]==0)out[0]=picture_read((u64)parcel,(u64)link,(u32)direction,(u64)to_parcel,(u64)to_link,out);
 }
 jlongArray result=(*env)->NewLongArray(env,5);
 if(result)(*env)->SetLongArrayRegion(env,result,0,5,out);
 return result;
}
/* 1.6.3 test, read only: the lanes of going from one road onto the next at its end, as the engine's own loader gives them (the call of
 * CRGItemGenerator::CheckNextLinkNRGInfo: CEntityGuide::Initialize with the road's whole guide list; CHafkParcel::GetGuide then sets the
 * lane list, CEntityGuide+0x54, from a type 2 record). out = {status, lanes (-1: none set), records, of type 1, 2, 3, 4}. */
static int lanes_read(u64 parcel,u64 link,u32 direction,u64 to_parcel,u64 to_link,jlong *out) {
 struct api *a=&road_api;struct guide_api *q=&road_guide;
 if(!q->guide_load || !q->lane_list)return -40;
 union storage allocator,from,to,guide;
 zero(&allocator,sizeof(allocator));zero(&from,sizeof(from));zero(&to,sizeof(to));zero(&guide,sizeof(guide));
 int status=-5;out[1]=-1;
 a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&from,&allocator);a->entity_ctor(&to,&allocator);
 if(a->initialize(&from,parcel,link,0)==0 && a->initialize(&to,to_parcel,to_link,0)==0) {
  u64 id=q->guide_id(&from,(u8)direction);
  status=-41;
  if(id!=~(u64)0 && id!=0xffffffffULL) {
   struct array list;zero(&list,sizeof(list));list.grow=16;list.module=0x9550;
   q->guide_ctor(&guide,&allocator);
   status=-42;
   if(q->guide_init(&guide,&list,parcel,id)==0 && list.items && list.count<=64) {
    u8 *items=(u8 *)list.items;
    out[2]=list.count;
    for(u32 i=0;i<list.count;i++){u8 k=items[i*0x200+0x1f1];if(k>=1&&k<=4)out[2+k]++;}
    status=q->guide_load(&guide,&from,&to,id,&list,direction)==0?0:-46;
    if(status==0){u8 *l=(u8 *)q->lane_list(&guide);if(l)out[1]=*(u32 *)(l+4);}
   }
   q->guide_dtor(&guide);q->guides_clear(&list);
  }
 }
 a->entity_dtor(&to);a->entity_dtor(&from);
 return status;
}
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_lanes(JNIEnv *env,jclass cls,jlong parcel,jlong link,jint direction,jlong to_parcel,jlong to_link) {
 (void)cls;
 jlong out[7];zero(out,sizeof(out));
 if(engine_range_count==0 || parcel==-1 || link==-1 || to_parcel==-1 || to_link==-1 || direction<0 || direction>1)out[0]=-32;
 else {
  out[0]=road_bind();
  if(out[0]==0)out[0]=lanes_read((u64)parcel,(u64)link,(u32)direction,(u64)to_parcel,(u64)to_link,out);
 }
 jlongArray result=(*env)->NewLongArray(env,7);
 if(result)(*env)->SetLongArrayRegion(env,result,0,7,out);
 return result;
}
/* {status, road type, class, rank, speed category, lanes, link type} of a road, -1 for what this engine does not give: plain getters of
 * the stock's link. Its guide distances go by the road type and the link type (CRGOption::GetConvRoadType, CRGILSList::MakeRGTarget);
 * the others are for the record. */
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_kind(JNIEnv *env,jclass cls,jlong parcel,jlong link) {
 (void)cls;
 jlong out[7];zero(out,sizeof(out));
 if(engine_range_count==0 || parcel==-1 || link==-1)out[0]=-32;
 else out[0]=road_bind();
 if(out[0]==0) {
  struct api *a=&road_api;
  union storage allocator,entity;zero(&allocator,sizeof(allocator));zero(&entity,sizeof(entity));
  a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&entity,&allocator);
  if(a->initialize(&entity,(u64)parcel,(u64)link,0)!=0)out[0]=-5;
  else for(int i=0;i<6;i++)out[i+1]=road_guide.kind[i]?(jlong)(road_guide.kind[i](&entity)&0xffff):-1;
  a->entity_dtor(&entity);
 }
 jlongArray result=(*env)->NewLongArray(env,7);
 if(result)(*env)->SetLongArrayRegion(env,result,0,7,out);
 return result;
}
/* 1.8.0 (approval 112), read only: the roads the engine itself finds at the end of a road, with what its side street maths goes by
 * (Turn::CInformation, epp/StockStreets): out = {status, id, link type, underpass, nation (-1: not given), n, then eleven for each road:
 * parcel, link, id, begins here, may be entered, link type, complex, node x, y, next point x, y}. Spawn's entry (stride 0x58): +0x40 the
 * road begins at this node, +0x4d bit 0 it may be entered from here. The road itself is among them. One road that cannot be read: none.
 * Bound apart from the lookups: without these the rest goes on. */
#define OUTS_HEAD 6
#define OUTS_ROW 11
struct outs_api { u64 (*abs_id)(void *); u32 (*complex_road)(void *); u32 (*nation)(u32); };
static struct outs_api outs_fn;
static u64 outs_bound;
static int outs_read(u64 parcel,u64 link,u32 direction,jlong *out) {
 struct api *a=&road_api;struct geometry_api *g=&road_geometry;struct guide_api *q=&road_guide;
 union storage allocator,entity;zero(&allocator,sizeof(allocator));zero(&entity,sizeof(entity));
 a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&entity,&allocator);
 if(a->initialize(&entity,parcel,link,0)!=0){a->entity_dtor(&entity);return -5;}
 out[1]=(jlong)outs_fn.abs_id(&entity);out[2]=q->kind[5](&entity)&0xffff;out[3]=a->underpass(&entity);
 out[4]=outs_fn.nation?(jlong)outs_fn.nation(0):-1;
 struct array edges;zero(&edges,sizeof(edges));edges.grow=16;edges.module=0x2100;
 struct array view;
 int status=roads_at(a,&entity,&edges,&view,parcel,link,direction);
 status=status==-1?-33:status?status:view.count>ROAD_OUTS || (view.count && !view.items)?-6:0;
 for(u32 i=0;status==0 && i<view.count;i++) {
  u8 *entry=(u8 *)view.items+i*0x58;jlong *r=out+OUTS_HEAD+i*OUTS_ROW;
  union storage from,road;zero(&from,sizeof(from));zero(&road,sizeof(road));
  r[0]=(jlong)*(u64 *)entry;r[1]=(jlong)*(u64 *)(entry+8);r[3]=entry[0x40]!=0;r[4]=entry[0x4d]&1;
  a->allocator_ctor(&from,a->allocator_default());a->entity_ctor(&road,&from);
  if(a->initialize(&road,(u64)r[0],(u64)r[1],0)!=0)status=-7;
  else {
   r[2]=(jlong)outs_fn.abs_id(&road);r[5]=q->kind[5](&road)&0xffff;r[6]=outs_fn.complex_road(&road);
   struct array points;zero(&points,sizeof(points));points.grow=16;points.module=0x2100;
   if(g->position(&road,&points)!=0 || !points.items || points.count<2 || points.count>8192)status=-31;
   else {
    struct point_i32 *p=(struct point_i32 *)points.items;u32 n=points.count;
    struct point_i32 node=r[3]?p[0]:p[n-1],next=r[3]?p[1]:p[n-2];
    r[7]=node.x;r[8]=node.y;r[9]=next.x;r[10]=next.y;
   }
   g->points_clear(&points);
  }
  a->entity_dtor(&road);
 }
 /* 1.2.0 (approval 357): every road must have its end at the one junction, or the "begins here" byte is read wrong */
 for(u32 i=1;engine_v040 && status==0 && i<view.count;i++)
  if(out[OUTS_HEAD+i*OUTS_ROW+7]!=out[OUTS_HEAD+7] || out[OUTS_HEAD+i*OUTS_ROW+8]!=out[OUTS_HEAD+8])status=-62;
 if(status==0)out[5]=view.count;
 a->array_clear(&edges);a->entity_dtor(&entity);
 return status;
}
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_outs(JNIEnv *env,jclass cls,jlong parcel,jlong link,jint direction) {
 (void)cls;
 jlong out[OUTS_HEAD+OUTS_ROW*ROAD_OUTS];zero(out,sizeof(out));
 if(engine_range_count==0 || parcel==-1 || link==-1 || direction<0 || direction>1)out[0]=-32;
 else out[0]=road_bind();
 if(out[0]==0 && outs_bound!=engine_ranges[0]) {
  *(void **)(&outs_fn.abs_id)=resolve("_ZN11CEntityLink8GetAbsIdEv");
  *(void **)(&outs_fn.complex_road)=resolve("_ZN11CEntityLink14GetAttrComplexEv");
  *(void **)(&outs_fn.nation)=resolve("_ZN11CNaviConfig9GetNationENS_11eNationParmE");
  outs_bound=engine_ranges[0]; /* once for the engine mapped: dlsym is slow here */
 }
 if(out[0]==0 && !(outs_fn.abs_id && outs_fn.complex_road && road_guide.kind[5]))out[0]=-40;
 if(out[0]==0)out[0]=outs_read((u64)parcel,(u64)link,(u32)direction,out);
 int n=out[0]==0?OUTS_HEAD+OUTS_ROW*(int)out[5]:1;
 jlongArray result=(*env)->NewLongArray(env,n);
 if(result)(*env)->SetLongArrayRegion(env,result,0,n,out);
 return result;
}
/* 0.3.0 (approval 219), read only, for the drive record: the name of a road, as the engine reads it for its own current road
 * (CPointInfo::GetRoadNameOnly): the link's name number, the string of that number, its text in the engine's language. out = {status, language,
 * the 16-bit letters}; status -50: the road has none. The text is the engine's string object's, so it is copied before that goes. Bound apart
 * from the lookups: without these the rest goes on. */
#define NAME_HEAD 2
#define NAME_MOST 40
struct name_api {
 u64 (*parcel_id)(void *);u64 (*name_id)(void *,u8);
 void (*string_ctor)(void *,const void *);void (*string_dtor)(void *);int (*string_init)(void *,u64,u64,u8);
 void *(*text)(void *,u16);const u16 *(*buffer)(const void *);u32 (*length)(const void *);
 const u16 *(*language)(int);u32 (*first_language)(void);
};
static struct name_api name_fn;
static u64 name_tried;
static int name_ready;
static void name_bind(void) {
 struct name_api *n=&name_fn;
 *(void **)(&n->parcel_id)=resolve("_ZN11CEntityLink11GetParcelIdEv");
 *(void **)(&n->name_id)=resolve("_ZN11CEntityLink14GetRoadNameSidEh");
 *(void **)(&n->string_ctor)=resolve("_ZN13CEntityStringC2ERK16mEntityAllocator");
 *(void **)(&n->string_dtor)=resolve("_ZN13CEntityStringD2Ev");
 *(void **)(&n->string_init)=resolve("_ZN13CEntityString10InitializeEyyh");
 *(void **)(&n->text)=resolve("_ZN13CEntityString9GetStringEt");
 *(void **)(&n->buffer)=resolve("_ZNK4mStr9GetBufferEv");
 *(void **)(&n->length)=resolve("_ZNK4mStr9GetLengthEv");
 *(void **)(&n->language)=resolve("_ZN11CNaviConfig11GetLanguageENS_5eLangE");
 *(void **)(&n->first_language)=resolve("_ZN11CNaviConfig18GetDefaultLangCodeEv");
 name_ready=n->parcel_id && n->name_id && n->string_ctor && n->string_dtor && n->string_init && n->text && n->buffer && n->length
  && n->language && n->first_language;
}
static int name_read(u64 parcel,u64 link,jlong *out,int *count) {
 struct api *a=&road_api;struct name_api *n=&name_fn;
 union storage allocator,entity;zero(&allocator,sizeof(allocator));zero(&entity,sizeof(entity));
 a->allocator_ctor(&allocator,a->allocator_default());a->entity_ctor(&entity,&allocator);
 int status=a->initialize(&entity,parcel,link,0)!=0?-5:0;
 u64 id=~(u64)0,own=0;
 if(status==0){id=n->name_id(&entity,0xff);own=n->parcel_id(&entity);if(id==~(u64)0)status=-50;}
 a->entity_dtor(&entity);
 if(status)return status;
 union storage from,string;zero(&from,sizeof(from));zero(&string,sizeof(string));
 a->allocator_ctor(&from,a->allocator_default());n->string_ctor(&string,&from);
 if(n->string_init(&string,own,id,0)<0)status=-51;
 else {
  const u16 *l=n->language(0);
  u32 language=l?*l:n->first_language()&0xffff;
  void *text=n->text(&string,(u16)language);
  if(!text){language=n->first_language()&0xffff;text=n->text(&string,(u16)language);}
  out[1]=language;
  if(!text)status=-52;
  else {
   u32 length=n->length(text)&0xffff;const u16 *letters=n->buffer(text);
   if(!letters)length=0;
   if(length>NAME_MOST)length=NAME_MOST;
   for(u32 i=0;i<length && letters[i];i++)out[NAME_HEAD+(*count)++]=letters[i];
   if(*count==0)status=-50;
  }
 }
 n->string_dtor(&string);
 return status;
}
JNIEXPORT jlongArray JNICALL Java_epp_MapLib_name(JNIEnv *env,jclass cls,jlong parcel,jlong link) {
 (void)cls;
 jlong out[NAME_HEAD+NAME_MOST];zero(out,sizeof(out));int count=0;
 if(engine_range_count==0 || parcel==-1 || link==-1)out[0]=-32;
 else out[0]=road_bind();
 if(out[0]==0 && name_tried!=engine_ranges[0]){name_bind();name_tried=engine_ranges[0];} /* once for the engine mapped: dlsym is slow here */
 if(out[0]==0 && !name_ready)out[0]=-40;
 if(out[0]==0)out[0]=name_read((u64)parcel,(u64)link,out,&count);
 int n=out[0]==0?NAME_HEAD+count:1;
 jlongArray result=(*env)->NewLongArray(env,n);
 if(result)(*env)->SetLongArrayRegion(env,result,0,n,out);
 return result;
}
