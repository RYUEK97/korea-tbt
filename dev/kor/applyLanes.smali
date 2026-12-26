.method public static applyLanes(Ljava/lang/Object;)V
    .registers 16

    invoke-static {}, Lepp/Gate;->tbt()Z
    move-result v0
    if-nez v0, :epp_tbt_on
    return-void
    :epp_tbt_on

    sget-object v0, Lcom/daudio/app/dipo/e/u;->sNavi:Lcom/daudio/app/dipo/e/u;

    if-nez v0, :al_have

    return-void

    :al_have
    iget-boolean v1, v0, Lcom/daudio/app/dipo/e/u;->mSess:Z

    if-nez v1, :al_live

    return-void

    :al_live
    if-nez p0, :al_msg

    return-void

    :al_msg
    check-cast p0, Lcom/tcc/iap2/Iap2NotiMsg;

    invoke-virtual {p0}, Lcom/tcc/iap2/Iap2NotiMsg;->getItemGroup()Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;

    move-result-object v1

    if-nez v1, :al_grp

    return-void

    :al_grp
    invoke-static {}, Lepp/KorLanes;->begin()V

    const/16 v2, 0x8

    new-array v10, v2, [I

    new-array v11, v2, [I

    new-array v12, v2, [I

    new-array v13, v2, [I

    const/4 v9, 0x0

    const/4 v4, 0x0

    const/4 v6, 0x0

    const/4 v14, -0x1

    invoke-virtual {v1}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->getItemCnt()I

    move-result v2

    const/4 v3, 0x0

    :al_items
    if-ge v3, v2, :al_frame

    invoke-virtual {v1, v3}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;->getObjItem(I)Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;

    move-result-object v4

    if-nez v4, :al_item

    goto :al_next

    :al_item
    invoke-virtual {v4}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;->getItemParamType()I

    move-result v5

    invoke-virtual {v4}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;->getItemId()I

    move-result v8

    const/4 v7, 0x1

    if-ne v8, v7, :al_not_idx

    const/4 v7, 0x5

    if-eq v5, v7, :al_idx

    const/16 v7, 0x8

    if-ne v5, v7, :al_not_idx

    :al_idx
    invoke-virtual {v4}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;->getItemIntArray()[I

    move-result-object v7

    if-eqz v7, :al_not_idx

    array-length v8, v7

    if-lez v8, :al_not_idx

    const/4 v8, 0x0

    aget v14, v7, v8

    :al_not_idx
    const/16 v7, 0xd

    if-ne v5, v7, :al_next

    invoke-virtual {v4}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;->getItemId()I

    move-result v5

    const/4 v7, 0x2

    if-ne v5, v7, :al_next

    invoke-virtual {v4}, Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjItem;->getItemGroupArray()[Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;

    move-result-object v6

    if-eqz v6, :al_next

    # the car's library sends each lane as an item of its own: the lanes add up over the items
    array-length v8, v6

    const/4 v15, 0x0

    :al_one
    if-ge v15, v8, :al_next

    const/16 v5, 0x8

    if-ge v9, v5, :al_next

    aget-object v4, v6, v15

    invoke-static {v4}, Lcom/daudio/app/dipo/e/u;->laneOne(Lcom/tcc/iap2/Iap2NotiMsg$Iap2ObjGroup;)[I

    move-result-object v4

    const/4 v5, 0x0

    aget v7, v4, v5

    aput v7, v10, v9

    const/4 v5, 0x1

    aget v7, v4, v5

    aput v7, v11, v9

    const/4 v5, 0x2

    aget v7, v4, v5

    aput v7, v12, v9

    const/4 v5, 0x3

    aget v7, v4, v5

    aput v7, v13, v9

    add-int/lit8 v9, v9, 0x1

    add-int/lit8 v15, v15, 0x1

    goto :al_one

    :al_next
    add-int/lit8 v3, v3, 0x1

    goto :al_items

    :al_frame
    const/16 v2, 0x51

    new-array v2, v2, [B

    const/16 v3, -0xf

    const/4 v4, 0x0

    aput-byte v3, v2, v4

    int-to-byte v3, v9

    const/4 v4, 0x1

    aput-byte v3, v2, v4

    const/4 v3, 0x0

    :al_pack
    if-ge v3, v9, :al_send

    aget v4, v10, v3

    int-to-byte v4, v4

    add-int/lit8 v5, v3, 0x3

    aput-byte v4, v2, v5

    const/4 v5, 0x0

    :al_slot
    const/4 v7, 0x3

    if-ge v5, v7, :al_slot_done

    if-nez v5, :al_s1

    aget v4, v11, v3

    goto :al_put

    :al_s1
    const/4 v7, 0x1

    if-ne v5, v7, :al_s2

    aget v4, v12, v3

    goto :al_put

    :al_s2
    aget v4, v13, v3

    :al_put
    mul-int/lit8 v7, v3, 0x3

    add-int/lit8 v7, v7, 0x13

    add-int/2addr v7, v5

    int-to-byte v4, v4

    aput-byte v4, v2, v7

    add-int/lit8 v5, v5, 0x1

    goto :al_slot

    :al_slot_done
    add-int/lit8 v3, v3, 0x1

    goto :al_pack

    :al_send
    invoke-static {v14}, Lepp/KorLanes;->end(I)V

    sget-object v0, Lcom/daudio/app/dipo/e/u;->sLaneMap:Ljava/util/HashMap;

    invoke-static {v14}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    invoke-virtual {v0, v1, v2}, Ljava/util/HashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    invoke-static {}, Lcom/daudio/app/dipo/e/u;->flushLanes()V

    return-void
.end method
