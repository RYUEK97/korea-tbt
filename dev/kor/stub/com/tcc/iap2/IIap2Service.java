package com.tcc.iap2;
/** test stand-in for the head unit's iAP2 service: the one call epp/KorOneAsk makes to it, by name; never in the dex */
public interface IIap2Service {
    boolean Iap2SvcStartRouteGuidanceUpdate(String[] part, boolean a, boolean b);
}
