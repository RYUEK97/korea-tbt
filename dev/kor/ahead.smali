.method private static ahead(Ljava/util/LinkedHashMap;[IILcom/daudio/app/dipo/e/c;)I
    .registers 15

    array-length v0, p1

    if-ge p2, v0, :ah_number

    aget v0, p1, p2

    goto :ah_get

    # 1.5.9.10: Naver Map has one turn in this list, every time (K7: 22,873 updates), so that nothing was ever found here: no list
    # in the HUD, no next turn for KorTbt (askNext, the destination's flag). Its next turns have the numbers after the one
    # ahead, as many as it counts (K7: there and new in 17,370 of 17,667 updates). A number past the count is an older route's.
    :ah_number
    if-lez v0, :ah_none

    const/4 v0, 0x0

    aget v0, p1, v0

    if-ltz v0, :ah_none

    # 1.2.2 (approvals 379 and 381): without what is only passed by
    invoke-static {v0, p2}, Lepp/KorTbt;->rowAt(II)I

    move-result v0

    if-ltz v0, :ah_none

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->count(Lcom/daudio/app/dipo/e/c;)I

    move-result v1

    if-ge v0, v1, :ah_none

    :ah_get
    invoke-static {v0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v0

    invoke-virtual {p0, v0}, Ljava/util/LinkedHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    if-eqz v9, :ah_none

    check-cast v9, Lcom/daudio/app/dipo/e/v;

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->f(Lcom/daudio/app/dipo/e/v;)I

    move-result v6

    array-length v1, p1

    if-lt p2, v1, :ah_dist

    invoke-static {p2, v6}, Lepp/KorTbt;->rowDist(II)I

    move-result v6

    :ah_dist
    if-lez v6, :ah_none

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->a(Lcom/daudio/app/dipo/e/v;)I

    move-result v2

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->b(Lcom/daudio/app/dipo/e/v;)I

    move-result v3

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->c(Lcom/daudio/app/dipo/e/v;)I

    move-result v4

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->d(Lcom/daudio/app/dipo/e/v;)I

    move-result v5

    invoke-static {v2, v3, v4, v5}, Lcom/daudio/app/dipo/e/u;->aheadIcon(IIII)I

    move-result v1

    if-eqz v1, :ah_none

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v7

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->e(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v8

    move v0, p2

    invoke-static/range {v0 .. v8}, Lepp/KorTbt;->ahead(IIIIIIILjava/lang/String;Ljava/lang/String;)I

    move-result v0

    return v0

    :ah_none
    const/4 v0, 0x0

    return v0
.end method
