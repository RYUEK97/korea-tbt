.method private kor(ILjava/lang/Integer;Lcom/daudio/app/dipo/e/c;)[I
    .registers 16

    if-eqz p2, :kor_plain

    if-eqz p3, :kor_plain

    iget-object v10, p0, Lcom/daudio/app/dipo/e/u;->Am:Ljava/util/LinkedHashMap;

    if-eqz v10, :kor_plain

    invoke-virtual {v10, p2}, Ljava/util/LinkedHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v10

    if-eqz v10, :kor_plain

    check-cast v10, Ljava/util/LinkedHashMap;

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->e(Lcom/daudio/app/dipo/e/c;)[I

    move-result-object v11

    if-eqz v11, :kor_plain

    array-length v1, v11

    if-eqz v1, :kor_plain

    const/4 v1, 0x0

    aget v1, v11, v1

    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v11

    invoke-virtual {v10, v11}, Ljava/util/LinkedHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v10

    if-eqz v10, :kor_plain

    check-cast v10, Lcom/daudio/app/dipo/e/v;

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->between(Lcom/daudio/app/dipo/e/v;)I

    move-result v0

    invoke-static {v0}, Lepp/KorTbt;->between(I)V

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->count(Lcom/daudio/app/dipo/e/c;)I

    move-result v0

    invoke-static {v0}, Lepp/KorTbt;->list(I)V

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->g(Lcom/daudio/app/dipo/e/c;)I

    move-result v0

    invoke-static {v0}, Lepp/KorTbt;->trip(I)V

    iget v0, p3, Lcom/daudio/app/dipo/e/c;->ba:I

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->c(Lcom/daudio/app/dipo/e/c;)Ljava/lang/String;

    move-result-object v2

    invoke-static {v0, v2}, Lepp/KorTbt;->seen(ILjava/lang/String;)V

    move v0, p1

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->a(Lcom/daudio/app/dipo/e/v;)I

    move-result v2

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->b(Lcom/daudio/app/dipo/e/v;)I

    move-result v3

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->c(Lcom/daudio/app/dipo/e/v;)I

    move-result v4

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->d(Lcom/daudio/app/dipo/e/v;)I

    move-result v5

    iget v6, p3, Lcom/daudio/app/dipo/e/c;->ba:I

    invoke-static {p3}, Lcom/daudio/app/dipo/e/c;->a(Lcom/daudio/app/dipo/e/c;)I

    move-result v7

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v8

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->e(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v9

    invoke-static {v10}, Lcom/daudio/app/dipo/e/v;->angles(Lcom/daudio/app/dipo/e/v;)[I

    move-result-object v10

    invoke-static/range {v0 .. v10}, Lepp/KorTbt;->turn(IIIIIIIILjava/lang/String;Ljava/lang/String;[I)[I

    move-result-object v10

    iget-object v11, p0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;

    invoke-static {v11}, Lepp/KorTbt;->send(Landroid/content/Context;)V

    sget-boolean v0, Lcom/daudio/app/dipo/e/u;->sLaneOn:Z

    sget v1, Lcom/daudio/app/dipo/e/u;->sLaneCur:I

    iget-object v11, p0, Lcom/daudio/app/dipo/e/u;->Ak:Lcom/hkmc/cluster/NavigationCluster;

    invoke-static {v11, v0, v1}, Lepp/KorTbt;->junction(Lcom/hkmc/cluster/NavigationCluster;ZI)V

    sget-object v11, Lepp/KorTbt;->name:Ljava/lang/String;

    if-eqz v11, :kor_out

    invoke-direct {p0, v11}, Lcom/daudio/app/dipo/e/u;->aO(Ljava/lang/String;)V

    :kor_out
    return-object v10

    :kor_plain
    invoke-static {p1}, Lepp/KorTbt;->plain(I)[I

    move-result-object v10

    iget-object v11, p0, Lcom/daudio/app/dipo/e/u;->mContext:Landroid/content/Context;

    invoke-static {v11}, Lepp/KorTbt;->send(Landroid/content/Context;)V

    return-object v10
.end method
