package kr.co.bootpay.pg.service;

import kr.co.bootpay.pg.BootpayObject;

import java.net.URLEncoder;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 마켓플레이스(리셀러) API. 리셀러 본인 키(client_key/secret_key)로 부른다.
 *
 * <p>body 로 받는 {@code Map} 은 넘긴 키만 그대로 보낸다 — 값이 null 인 키도 보낸다.
 * 바꾸지 않을 키는 Map 에 넣지 않는다.</p>
 */
public class ResellerService {

    private static String seg(String value, String name) throws Exception {
        if (value == null || value.trim().isEmpty()) throw new Exception(name + " 값이 비어있습니다.");
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
    }

    private static void require(String value, String name) throws Exception {
        if (value == null || value.trim().isEmpty()) throw new Exception(name + " 값이 비어있습니다.");
    }

    private static Map<String, Object> body(Map<String, Object> params) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (params != null) body.putAll(params);
        return body;
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) map.put(key, value);
    }

    // null · 빈 문자열 · 빈 컬렉션은 쿼리에서 뺀다
    private static Map<String, Object> query(Object... pairs) {
        Map<String, Object> query = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            Object value = pairs[i + 1];
            if (value == null) continue;
            if (value instanceof CharSequence && ((CharSequence) value).length() == 0) continue;
            if (value instanceof Collection && ((Collection<?>) value).isEmpty()) continue;
            query.put((String) pairs[i], value);
        }
        return query;
    }

    // ── 가맹점 ──

    static public HashMap<String, Object> createSeller(BootpayObject bootpay, Map<String, Object> params) throws Exception {
        if (params == null) throw new Exception("params 값이 비어있습니다.");
        return bootpay.doRequest("POST", "reseller/seller", null, body(params), null);
    }

    static public HashMap<String, Object> listSellers(BootpayObject bootpay, Integer page, Integer limit) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller", query("page", page, "limit", limit), null, null);
    }

    static public HashMap<String, Object> lookupSeller(BootpayObject bootpay, String providerId) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller/" + seg(providerId, "providerId"), null, null, null);
    }

    static public HashMap<String, Object> updateSeller(BootpayObject bootpay, String providerId, Map<String, Object> params) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId");
        if (params == null || params.isEmpty()) throw new Exception("바꿀 값을 하나 이상 넣어주세요.");
        return bootpay.doRequest("PUT", path, null, body(params), null);
    }

    static public HashMap<String, Object> lookupResellerMe(BootpayObject bootpay) throws Exception {
        return bootpay.doRequest("GET", "reseller/me", null, null, null);
    }

    static public HashMap<String, Object> testDestroyProvider(BootpayObject bootpay, String providerId) throws Exception {
        return bootpay.doRequest("DELETE", "reseller/test/seller/" + seg(providerId, "providerId"), null, null, null);
    }

    // ── 프로젝트 ──

    static public HashMap<String, Object> listSellerApps(BootpayObject bootpay, String providerId, Integer page, Integer limit) throws Exception {
        require(providerId, "providerId");
        return bootpay.doRequest("GET", "reseller/seller/app",
                query("provider_id", providerId, "page", page, "limit", limit), null, null);
    }

    static public HashMap<String, Object> lookupSellerApp(BootpayObject bootpay, String appId) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller/app/" + seg(appId, "appId"), null, null, null);
    }

    static public HashMap<String, Object> createSellerApp(BootpayObject bootpay, String providerId, Map<String, Object> params) throws Exception {
        require(providerId, "providerId");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("provider_id", providerId);
        if (params != null) body.putAll(params);
        return bootpay.doRequest("POST", "reseller/seller/app", null, body, null);
    }

    static public HashMap<String, Object> retrySellerAppCommerce(BootpayObject bootpay, String appId) throws Exception {
        return bootpay.doRequest("PUT", "reseller/seller/app/commerce/" + seg(appId, "appId"), null, null, null);
    }

    static public HashMap<String, Object> lookupCommerceWebhook(BootpayObject bootpay, String appId) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller/app/commerce/" + seg(appId, "appId") + "/webhook", null, null, null);
    }

    static public HashMap<String, Object> updateCommerceWebhook(BootpayObject bootpay, String appId, String url, List<String> events) throws Exception {
        String path = "reseller/seller/app/commerce/" + seg(appId, "appId") + "/webhook";
        if (url == null) throw new Exception("url 값이 비어있습니다. 웹훅을 끄려면 빈 문자열을 넣어주세요.");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        putIfNotNull(body, "events", events);
        return bootpay.doRequest("PUT", path, null, body, null);
    }

    // ── 결제수단 ──

    static public HashMap<String, Object> listSellerAppPaymentMethods(BootpayObject bootpay, String appId) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller/app/" + seg(appId, "appId") + "/payment-methods", null, null, null);
    }

    static public HashMap<String, Object> listPgs(BootpayObject bootpay, String pg) throws Exception {
        return bootpay.doRequest("GET", "reseller/pgs", query("pg", pg), null, null);
    }

    static public HashMap<String, Object> updateSellerAppPaymentLock(BootpayObject bootpay, String appId, boolean locked) throws Exception {
        String path = "reseller/seller/app/" + seg(appId, "appId") + "/payment-lock";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("locked", locked);
        return bootpay.doRequest("PUT", path, null, body, null);
    }

    static public HashMap<String, Object> updateSellerPaymentResources(BootpayObject bootpay, String appId, List<Map<String, Object>> resources) throws Exception {
        String path = "reseller/seller/app/resource/" + seg(appId, "appId");
        if (resources == null || resources.isEmpty()) throw new Exception("resources 값이 비어있습니다.");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("resources", resources);
        return bootpay.doRequest("PATCH", path, null, body, null);
    }

    static public HashMap<String, Object> lookupResellerBilling(BootpayObject bootpay, String sAt, String eAt, Integer page, Integer limit) throws Exception {
        return bootpay.doRequest("GET", "reseller/billing",
                query("s_at", sAt, "e_at", eAt, "page", page, "limit", limit), null, null);
    }

    // ── 키 ──

    static public HashMap<String, Object> listSellerAppKeyChains(BootpayObject bootpay, String appId) throws Exception {
        return bootpay.doRequest("GET", "reseller/seller/app/key-chain/" + seg(appId, "appId"), null, null, null);
    }

    static public HashMap<String, Object> createSellerAppKeyChain(BootpayObject bootpay, String appId, String target, String name, Map<String, Object> params) throws Exception {
        require(appId, "appId");
        require(target, "target");
        require(name, "name");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app_id", appId);
        body.put("target", target);
        body.put("name", name);
        if (params != null) body.putAll(params);
        return bootpay.doRequest("POST", "reseller/seller/app/key-chain", null, body, null);
    }

    static public HashMap<String, Object> revokeSellerAppKeyChain(BootpayObject bootpay, String keyChainId, String appId, String target) throws Exception {
        String path = "reseller/seller/app/key-chain/" + seg(keyChainId, "keyChainId");
        require(appId, "appId");
        require(target, "target");
        return bootpay.doRequest("DELETE", path, query("app_id", appId, "target", target), null, null);
    }

    static public HashMap<String, Object> listKeyChainScopes(BootpayObject bootpay, String target) throws Exception {
        require(target, "target");
        return bootpay.doRequest("GET", "reseller/scopes", query("target", target), null, null);
    }

    static public HashMap<String, Object> reissueSellerAppKeys(BootpayObject bootpay, String appId, String target) throws Exception {
        require(appId, "appId");
        require(target, "target");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app_id", appId);
        body.put("target", target);
        return bootpay.doRequest("POST", "reseller/seller/app/keys/reissue", null, body, null);
    }

    // ── 초대 ──

    static public HashMap<String, Object> memberInvite(BootpayObject bootpay, String appId, String email, Map<String, Object> params) throws Exception {
        require(appId, "appId");
        require(email, "email");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app_id", appId);
        body.put("email", email);
        if (params != null) body.putAll(params);
        return bootpay.doRequest("POST", "reseller/invite", null, body, null);
    }

    // ── 온보딩 ──

    static public HashMap<String, Object> createOnboardingSession(BootpayObject bootpay, String providerId, String kind, Map<String, Object> params) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding/session";
        require(kind, "kind");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("kind", kind);
        if (params != null) body.putAll(params);
        return bootpay.doRequest("POST", path, null, body, null);
    }

    static public HashMap<String, Object> listSellerOnboardings(BootpayObject bootpay, String providerId, String onboardingId) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding";
        return bootpay.doRequest("GET", path, query("onboarding_id", onboardingId), null, null);
    }

    static public HashMap<String, Object> submitSellerOnboarding(BootpayObject bootpay, String providerId, Map<String, Object> params, String idempotencyKey) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding";
        if (params == null) throw new Exception("params 값이 비어있습니다.");
        Map<String, String> headers = null;
        if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
            headers = new LinkedHashMap<>();
            headers.put("Idempotency-Key", idempotencyKey);
        }
        return bootpay.doRequest("POST", path, null, body(params), headers);
    }

    static public HashMap<String, Object> updateSellerOnboarding(BootpayObject bootpay, String providerId, String onboardingId, Map<String, Object> params) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding/" + seg(onboardingId, "onboardingId");
        if (params == null) throw new Exception("params 값이 비어있습니다.");
        return bootpay.doRequest("PUT", path, null, body(params), null);
    }

    static public HashMap<String, Object> createSellerFileGrant(BootpayObject bootpay, String providerId, String kind, String appId) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/files/grant";
        require(kind, "kind");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("kind", kind);
        putIfNotNull(body, "app_id", appId);
        return bootpay.doRequest("POST", path, null, body, null);
    }

    static public HashMap<String, Object> listAgreements(BootpayObject bootpay, String codes) throws Exception {
        return bootpay.doRequest("GET", "reseller/agreements", query("codes", codes), null, null);
    }

    static public HashMap<String, Object> listOnboardingDocuments(BootpayObject bootpay, String providerId, String onboardingId) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding/" + seg(onboardingId, "onboardingId") + "/documents";
        return bootpay.doRequest("GET", path, null, null, null);
    }

    static public HashMap<String, Object> downloadOnboardingDocument(BootpayObject bootpay, String providerId, String onboardingId, String kind) throws Exception {
        String path = "reseller/seller/" + seg(providerId, "providerId") + "/onboarding/" + seg(onboardingId, "onboardingId")
                + "/documents/" + seg(kind, "kind");
        return bootpay.doDownload(path, null);
    }

    // ── 리셀러 웹훅 ──

    static public HashMap<String, Object> lookupResellerWebhook(BootpayObject bootpay) throws Exception {
        return bootpay.doRequest("GET", "reseller/webhook", null, null, null);
    }

    static public HashMap<String, Object> updateResellerWebhook(BootpayObject bootpay, String url, List<String> events, Boolean rotateSecret) throws Exception {
        if (url == null) throw new Exception("url 값이 비어있습니다. 웹훅을 끄려면 빈 문자열을 넣어주세요.");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        putIfNotNull(body, "events", events);
        putIfNotNull(body, "rotate_secret", rotateSecret);
        return bootpay.doRequest("PUT", "reseller/webhook", null, body, null);
    }

    // ── 알림톡 ──

    static public HashMap<String, Object> linkAlimtalkChannel(BootpayObject bootpay, String kspId, List<String> appIds) throws Exception {
        require(kspId, "kspId");
        if (appIds == null || appIds.isEmpty()) throw new Exception("appIds 값이 비어있습니다.");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ksp_id", kspId);
        body.put("app_ids", appIds);
        return bootpay.doRequest("POST", "reseller/alimtalk/channel/link", null, body, null);
    }
}
