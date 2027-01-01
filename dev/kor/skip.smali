.method private skip(Ljava/lang/Integer;Lcom/daudio/app/dipo/e/c;)Lcom/daudio/app/dipo/e/c;
    .registers 14

    invoke-static {p2}, Lcom/daudio/app/dipo/e/c;->a(Lcom/daudio/app/dipo/e/c;)I

    move-result v0

    const/4 v1, 0x1

    if-ne v0, v1, :sk_off

    iget-object v8, p0, Lcom/daudio/app/dipo/e/u;->Am:Ljava/util/LinkedHashMap;

    if-eqz v8, :sk_off

    invoke-virtual {v8, p1}, Ljava/util/LinkedHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    if-eqz v8, :sk_off

    check-cast v8, Ljava/util/LinkedHashMap;

    # Naver Map's list: the turn ahead alone, the next ones by their numbers (ahead). Another app's list of more stays as it is
    invoke-static {p2}, Lcom/daudio/app/dipo/e/c;->e(Lcom/daudio/app/dipo/e/c;)[I

    move-result-object v0

    if-eqz v0, :sk_off

    array-length v2, v0

    if-ne v2, v1, :sk_off

    const/4 v2, 0x0

    aget v0, v0, v2

    if-ltz v0, :sk_off

    invoke-static {v0}, Lepp/KorTbt;->rows(I)V

    invoke-static {p2}, Lcom/daudio/app/dipo/e/c;->count(Lcom/daudio/app/dipo/e/c;)I

    move-result v7

    :sk_row
    if-ge v0, v7, :sk_end

    invoke-static {v0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    invoke-virtual {v8, v1}, Ljava/util/LinkedHashMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    if-eqz v9, :sk_end

    check-cast v9, Lcom/daudio/app/dipo/e/v;

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->a(Lcom/daudio/app/dipo/e/v;)I

    move-result v1

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->b(Lcom/daudio/app/dipo/e/v;)I

    move-result v2

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->c(Lcom/daudio/app/dipo/e/v;)I

    move-result v3

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->between(Lcom/daudio/app/dipo/e/v;)I

    move-result v4

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->desc(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v5

    invoke-static {v9}, Lcom/daudio/app/dipo/e/v;->e(Lcom/daudio/app/dipo/e/v;)Ljava/lang/String;

    move-result-object v6

    invoke-static/range {v0 .. v6}, Lepp/KorTbt;->row(IIIIILjava/lang/String;Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :sk_end

    add-int/lit8 v0, v0, 0x1

    goto :sk_row

    :sk_end
    iget v1, p2, Lcom/daudio/app/dipo/e/c;->ba:I

    invoke-static {v1}, Lepp/KorTbt;->moved(I)I

    move-result v0

    if-ltz v0, :sk_same

    sget v1, Lepp/KorTbt;->movedM:I

    invoke-static {p2, v0, v1}, Lcom/daudio/app/dipo/e/c;->moved(Lcom/daudio/app/dipo/e/c;II)Lcom/daudio/app/dipo/e/c;

    move-result-object v0

    return-object v0

    :sk_off
    invoke-static {}, Lepp/KorTbt;->rowsOff()V

    :sk_same
    return-object p2
.end method
