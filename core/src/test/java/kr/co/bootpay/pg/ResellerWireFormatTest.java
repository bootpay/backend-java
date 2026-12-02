package kr.co.bootpay.pg;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 마켓플레이스(리셀러) API 34개 — 요청 모양 검증 (네트워크 불필요).
 */
@DisplayName("Reseller API - Wire Format")
class ResellerWireFormatTest {

    private static HttpServer server;
    private static Bootpay bootpay;
    private static final ObjectMapper mapper = new ObjectMapper();

    private static volatile String lastMethod;
    private static volatile String lastRawPath;
    private static volatile String lastQuery;
    private static volatile String lastBody;
    private static volatile Map<String, String> lastHeaders;

    private static volatile int respStatus;
    private static volatile String respContentType;
    private static volatile byte[] respBody;
    private static volatile Map<String, String> respHeaders;

    @BeforeAll
    static void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ResellerWireFormatTest::capture);
        server.start();

        bootpay = Bootpay.withClientKey("reseller_ck", "reseller_sk", "PRODUCTION");
        bootpay.baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v2/";
    }

    @AfterAll
    static void tearDown() {
        if (server != null) server.stop(0);
    }

    @BeforeEach
    void reset() {
        respStatus = 200;
        respContentType = "application/json";
        respBody = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
        respHeaders = new HashMap<>();
    }

    private static void capture(HttpExchange exchange) throws java.io.IOException {
        lastMethod = exchange.getRequestMethod();
        lastRawPath = exchange.getRequestURI().getRawPath();
        lastQuery = exchange.getRequestURI().getRawQuery();
        lastBody = readBody(exchange);
        Map<String, String> headers = new HashMap<>();
        for (Map.Entry<String, List<String>> e : exchange.getRequestHeaders().entrySet()) {
            headers.put(e.getKey().toLowerCase(), e.getValue().get(0));
        }
        lastHeaders = headers;

        if (respContentType != null) exchange.getResponseHeaders().set("Content-Type", respContentType);
        for (Map.Entry<String, String> e : respHeaders.entrySet()) exchange.getResponseHeaders().set(e.getKey(), e.getValue());
        if (respBody.length == 0) {
            exchange.sendResponseHeaders(respStatus, -1);
            exchange.close();
            return;
        }
        exchange.sendResponseHeaders(respStatus, respBody.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(respBody);
        }
    }

    private static String readBody(HttpExchange exchange) throws java.io.IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = exchange.getRequestBody()) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) != -1) buffer.write(chunk, 0, read);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private static Map<String, Object> body() throws Exception {
        return mapper.readValue(lastBody, new TypeReference<Map<String, Object>>() {});
    }

    private static void assertRequest(String method, String path, String query) {
        assertEquals(method, lastMethod);
        assertEquals("/v2/" + path, lastRawPath);
        assertEquals(query, lastQuery);
        String expected = "Basic " + Base64.getEncoder().encodeToString("reseller_ck:reseller_sk".getBytes(StandardCharsets.UTF_8));
        assertEquals(expected, lastHeaders.get("authorization"));
    }

    private static void assertNoBody() {
        assertEquals("", lastBody, "본문이 없어야 합니다");
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    // ── 가맹점 ──

    @Test
    void createSeller() throws Exception {
        Map<String, Object> resource = map("pg", "nicepay", "method", "card", "sandbox", true);
        bootpay.createSeller(map("primary_key", "pk_1", "company_name", "셀러", "email", "a@b.com",
                "project", map("name", "기본"), "resources", Collections.singletonList(resource)));
        assertRequest("POST", "reseller/seller", null);
        Map<String, Object> b = body();
        assertEquals(Arrays.asList("primary_key", "company_name", "email", "project", "resources"), new ArrayList<>(b.keySet()));
        assertEquals("pk_1", b.get("primary_key"));
        assertFalse(b.containsKey("send_email"));
    }

    @Test
    void listSellers() throws Exception {
        bootpay.listSellers();
        assertRequest("GET", "reseller/seller", null);
        assertNoBody();

        bootpay.listSellers(2, null);
        assertRequest("GET", "reseller/seller", "page=2");
    }

    @Test
    void lookupSeller() throws Exception {
        bootpay.lookupSeller("prov 1/x");
        assertRequest("GET", "reseller/seller/prov%201%2Fx", null);
        assertNoBody();
    }

    @Test
    void updateSeller_sendsOnlyGivenKeysIncludingNull() throws Exception {
        bootpay.updateSeller("p1", map("homepage", "https://x.com", "biz_tel", null));
        assertRequest("PUT", "reseller/seller/p1", null);
        Map<String, Object> b = body();
        assertEquals(2, b.size());
        assertTrue(b.containsKey("biz_tel"));
        assertNull(b.get("biz_tel"));
        assertThrows(Exception.class, () -> bootpay.updateSeller("p1", new HashMap<String, Object>()));
    }

    @Test
    void lookupResellerMe() throws Exception {
        bootpay.lookupResellerMe();
        assertRequest("GET", "reseller/me", null);
        assertNoBody();
    }

    @Test
    void testDestroyProvider_emptyBody200IsSuccess() throws Exception {
        respBody = new byte[0];
        respContentType = null;
        HashMap<String, Object> res = bootpay.testDestroyProvider("p1");
        assertRequest("DELETE", "reseller/test/seller/p1", null);
        assertNoBody();
        assertEquals(200, res.get("http_status"));
        assertNull(res.get("error_code"));
    }

    // ── 프로젝트 ──

    @Test
    void pathIds_blankIsRejected() throws Exception {
        lastRawPath = null;
        assertThrows(Exception.class, () -> bootpay.lookupSeller(" "));
        assertThrows(Exception.class, () -> bootpay.lookupSeller("\t\n"));
        assertThrows(Exception.class, () -> bootpay.lookupSellerApp(""));
        assertThrows(Exception.class, () -> bootpay.downloadOnboardingDocument("p1", "ob1", "  "));
        assertNull(lastRawPath, "공백 id 면 요청을 보내지 않아야 합니다");
    }

    @Test
    void listSellerApps() throws Exception {
        bootpay.listSellerApps("p1");
        assertRequest("GET", "reseller/seller/app", "provider_id=p1");
        assertNoBody();
        bootpay.listSellerApps("p1", 1, 50);
        assertRequest("GET", "reseller/seller/app", "provider_id=p1&page=1&limit=50");
        assertThrows(Exception.class, () -> bootpay.listSellerApps(null));
    }

    @Test
    void lookupSellerApp() throws Exception {
        bootpay.lookupSellerApp("app1");
        assertRequest("GET", "reseller/seller/app/app1", null);
        assertNoBody();
    }

    @Test
    void createSellerApp_doesNotForceDefaults() throws Exception {
        bootpay.createSellerApp("p1", null);
        assertRequest("POST", "reseller/seller/app", null);
        assertEquals(map("provider_id", "p1"), body());

        bootpay.createSellerApp("p1", map("name", "앱", "real", "실물"));
        assertEquals(map("provider_id", "p1", "name", "앱", "real", "실물"), body());
    }

    @Test
    void retrySellerAppCommerce() throws Exception {
        bootpay.retrySellerAppCommerce("app1");
        assertRequest("PUT", "reseller/seller/app/commerce/app1", null);
        assertNoBody();
    }

    @Test
    void lookupCommerceWebhook() throws Exception {
        bootpay.lookupCommerceWebhook("app1");
        assertRequest("GET", "reseller/seller/app/commerce/app1/webhook", null);
        assertNoBody();
    }

    @Test
    void updateCommerceWebhook_keepsEmptyUrl() throws Exception {
        bootpay.updateCommerceWebhook("app1", "", null);
        assertRequest("PUT", "reseller/seller/app/commerce/app1/webhook", null);
        assertEquals(map("url", ""), body());

        bootpay.updateCommerceWebhook("app1", "https://hook", Arrays.asList("order.done"));
        assertEquals(map("url", "https://hook", "events", Arrays.asList("order.done")), body());
        assertThrows(Exception.class, () -> bootpay.updateCommerceWebhook("app1", null, null));
    }

    // ── 결제수단 ──

    @Test
    void listSellerAppPaymentMethods() throws Exception {
        bootpay.listSellerAppPaymentMethods("app1");
        assertRequest("GET", "reseller/seller/app/app1/payment-methods", null);
        assertNoBody();
    }

    @Test
    void listPgs() throws Exception {
        bootpay.listPgs();
        assertRequest("GET", "reseller/pgs", null);
        bootpay.listPgs("nicepay");
        assertRequest("GET", "reseller/pgs", "pg=nicepay");
        assertNoBody();
        bootpay.listPgs("");
        assertRequest("GET", "reseller/pgs", null);
    }

    @Test
    void updateSellerAppPaymentLock() throws Exception {
        bootpay.updateSellerAppPaymentLock("app1", false);
        assertRequest("PUT", "reseller/seller/app/app1/payment-lock", null);
        assertEquals(map("locked", false), body());
    }

    @Test
    void updateSellerPaymentResources_usesPatch() throws Exception {
        List<Map<String, Object>> resources = Collections.singletonList(map("pg", "nicepay", "method", "card", "status", "off"));
        bootpay.updateSellerPaymentResources("app1", resources);
        assertRequest("PATCH", "reseller/seller/app/resource/app1", null);
        assertEquals(map("resources", resources), body());
    }

    @Test
    void lookupResellerBilling() throws Exception {
        bootpay.lookupResellerBilling();
        assertRequest("GET", "reseller/billing", null);
        bootpay.lookupResellerBilling("2026-11-01", null, null, 100);
        assertRequest("GET", "reseller/billing", "s_at=2026-11-01&limit=100");
        bootpay.lookupResellerBilling("", "", null, null);
        assertRequest("GET", "reseller/billing", null);
        assertNoBody();
    }

    // ── 키 ──

    @Test
    void listSellerAppKeyChains() throws Exception {
        bootpay.listSellerAppKeyChains("app1");
        assertRequest("GET", "reseller/seller/app/key-chain/app1", null);
        assertNoBody();
    }

    @Test
    void createSellerAppKeyChain() throws Exception {
        bootpay.createSellerAppKeyChain("app1", "pg", "server", map("api_scopes", Arrays.asList("s1")));
        assertRequest("POST", "reseller/seller/app/key-chain", null);
        assertEquals(map("app_id", "app1", "target", "pg", "name", "server", "api_scopes", Arrays.asList("s1")), body());
    }

    @Test
    void revokeSellerAppKeyChain() throws Exception {
        bootpay.revokeSellerAppKeyChain("kc1", "app1", "commerce");
        assertRequest("DELETE", "reseller/seller/app/key-chain/kc1", "app_id=app1&target=commerce");
        assertNoBody();
        assertThrows(Exception.class, () -> bootpay.revokeSellerAppKeyChain("kc1", "app1", null));
    }

    @Test
    void listKeyChainScopes() throws Exception {
        bootpay.listKeyChainScopes("pg");
        assertRequest("GET", "reseller/scopes", "target=pg");
        assertNoBody();
        assertThrows(Exception.class, () -> bootpay.listKeyChainScopes(""));
    }

    @Test
    void reissueSellerAppKeys() throws Exception {
        bootpay.reissueSellerAppKeys("app1", "commerce");
        assertRequest("POST", "reseller/seller/app/keys/reissue", null);
        assertEquals(map("app_id", "app1", "target", "commerce"), body());
        assertThrows(Exception.class, () -> bootpay.reissueSellerAppKeys("app1", null));
        assertThrows(Exception.class, () -> bootpay.reissueSellerAppKeys(null, "pg"));
    }

    // ── 초대 ──

    @Test
    void memberInvite_noInviteTypeByDefault() throws Exception {
        bootpay.memberInvite("app1", "a@b.com", null);
        assertRequest("POST", "reseller/invite", null);
        assertEquals(map("app_id", "app1", "email", "a@b.com"), body());

        bootpay.memberInvite("app1", "a@b.com", map("level", "manager", "provider_level", "none"));
        assertEquals(map("app_id", "app1", "email", "a@b.com", "level", "manager", "provider_level", "none"), body());
    }

    // ── 온보딩 ──

    @Test
    void createOnboardingSession() throws Exception {
        bootpay.createOnboardingSession("p1", "pg_join", map("allowed_pgs", Arrays.asList("nicepay")));
        assertRequest("POST", "reseller/seller/p1/onboarding/session", null);
        assertEquals(map("kind", "pg_join", "allowed_pgs", Arrays.asList("nicepay")), body());
    }

    @Test
    void listSellerOnboardings() throws Exception {
        bootpay.listSellerOnboardings("p1");
        assertRequest("GET", "reseller/seller/p1/onboarding", null);
        bootpay.listSellerOnboardings("p1", "ob1");
        assertRequest("GET", "reseller/seller/p1/onboarding", "onboarding_id=ob1");
        bootpay.listSellerOnboardings("p1", "");
        assertRequest("GET", "reseller/seller/p1/onboarding", null);
        assertNoBody();
    }

    @Test
    void submitSellerOnboarding_idempotencyHeader() throws Exception {
        bootpay.submitSellerOnboarding("p1", map("pg_alias", "nicepay", "seller_type", 4));
        assertRequest("POST", "reseller/seller/p1/onboarding", null);
        assertNull(lastHeaders.get("idempotency-key"));
        assertEquals(map("pg_alias", "nicepay", "seller_type", 4), body());

        bootpay.submitSellerOnboarding("p1", map("pg_alias", "nicepay"), "idem-1");
        assertEquals("idem-1", lastHeaders.get("idempotency-key"));
    }

    @Test
    void updateSellerOnboarding() throws Exception {
        bootpay.updateSellerOnboarding("p1", "ob1", map("agreements", new ArrayList<Object>(), "remove_business_license", true));
        assertRequest("PUT", "reseller/seller/p1/onboarding/ob1", null);
        assertEquals(map("agreements", new ArrayList<Object>(), "remove_business_license", true), body());
        assertNull(lastHeaders.get("idempotency-key"));
    }

    @Test
    void createSellerFileGrant() throws Exception {
        bootpay.createSellerFileGrant("p1", "business_license");
        assertRequest("POST", "reseller/seller/p1/files/grant", null);
        assertEquals(map("kind", "business_license"), body());
        bootpay.createSellerFileGrant("p1", "business_license", "app1");
        assertEquals(map("kind", "business_license", "app_id", "app1"), body());
    }

    @Test
    void listAgreements_topLevelArray() throws Exception {
        respBody = "[{\"code\":\"pg_terms\",\"version\":3}]".getBytes(StandardCharsets.UTF_8);
        HashMap<String, Object> res = bootpay.listAgreements("pg_terms,privacy_third_party");
        assertRequest("GET", "reseller/agreements", "codes=pg_terms%2Cprivacy_third_party");
        assertNoBody();
        assertEquals(1, ((List<?>) res.get("data")).size());
        bootpay.listAgreements();
        assertRequest("GET", "reseller/agreements", null);
        bootpay.listAgreements("");
        assertRequest("GET", "reseller/agreements", null);
    }

    @Test
    void listOnboardingDocuments() throws Exception {
        bootpay.listOnboardingDocuments("p1", "ob1");
        assertRequest("GET", "reseller/seller/p1/onboarding/ob1/documents", null);
        assertNoBody();
    }

    @Test
    void downloadOnboardingDocument_returnsBytes() throws Exception {
        byte[] pdf = new byte[]{0x25, 0x50, 0x44, 0x46, (byte) 0xff, 0x00};
        respBody = pdf;
        respContentType = "application/pdf";
        respHeaders.put("Content-Disposition", "inline; filename=\"license.pdf\"");
        HashMap<String, Object> res = bootpay.downloadOnboardingDocument("p1", "ob1", "business_license");
        assertRequest("GET", "reseller/seller/p1/onboarding/ob1/documents/business_license", null);
        assertNoBody();
        assertArrayEquals(pdf, (byte[]) res.get("data"));
        assertEquals("application/pdf", res.get("content_type"));
        assertEquals("license.pdf", res.get("filename"));
        assertEquals(200, res.get("http_status"));
    }

    @Test
    void downloadOnboardingDocument_jsonErrorIsParsed() throws Exception {
        respStatus = 404;
        respBody = "{\"error_code\":\"PW_BUSINESS_LICENSE_NOT_FOUND\",\"message\":\"없음\"}".getBytes(StandardCharsets.UTF_8);
        HashMap<String, Object> res = bootpay.downloadOnboardingDocument("p1", "ob1", "business_license");
        assertEquals("PW_BUSINESS_LICENSE_NOT_FOUND", res.get("error_code"));
        assertEquals(404, res.get("http_status"));
    }

    @Test
    void downloadOnboardingDocument_json2xxIsNotAFile() throws Exception {
        respStatus = 200;
        respContentType = "application/json; charset=utf-8";
        respBody = "{\"error_code\":\"UNEXPECTED\",\"message\":\"파일 아님\"}".getBytes(StandardCharsets.UTF_8);
        HashMap<String, Object> res = bootpay.downloadOnboardingDocument("p1", "ob1", "business_license");
        assertFalse(res.get("data") instanceof byte[], "JSON 응답은 파일 바이트로 돌려주지 않아야 합니다");
        assertFalse(res.containsKey("content_type"));
        assertEquals("UNEXPECTED", res.get("error_code"));
    }

    @Test
    void downloadOnboardingDocument_json2xxWithoutErrorCodeGetsFallback() throws Exception {
        respStatus = 200;
        respBody = "{\"message\":\"파일 아님\"}".getBytes(StandardCharsets.UTF_8);
        HashMap<String, Object> res = bootpay.downloadOnboardingDocument("p1", "ob1", "business_license");
        assertFalse(res.containsKey("data"));
        assertEquals(-100, res.get("error_code"));
        assertEquals("파일 아님", res.get("message"));
        assertEquals(200, res.get("http_status"));
    }

    @Test
    void downloadOnboardingDocument_unparsableErrorGetsFallback() throws Exception {
        respStatus = 502;
        respContentType = "text/html";
        respBody = "<html>bad gateway</html>".getBytes(StandardCharsets.UTF_8);
        HashMap<String, Object> res = bootpay.downloadOnboardingDocument("p1", "ob1", "business_license");
        assertEquals(-100, res.get("error_code"));
        assertEquals("<html>bad gateway</html>", res.get("message"));
        assertEquals(502, res.get("http_status"));
    }

    private static Object downloadFilename(String disposition) throws Exception {
        respContentType = "application/pdf";
        respBody = new byte[]{1};
        respHeaders.put("Content-Disposition", disposition);
        return bootpay.downloadOnboardingDocument("p1", "ob1", "business_license").get("filename");
    }

    @Test
    void downloadOnboardingDocument_filenameParsing() throws Exception {
        assertEquals("a;b.pdf", downloadFilename("attachment; filename=\"a;b.pdf\""));
        assertEquals("say \"hi\".pdf", downloadFilename("attachment; filename=\"say \\\"hi\\\".pdf\""));
        assertEquals("plain.pdf", downloadFilename("attachment; filename=plain.pdf"));
        assertEquals("한글.pdf", downloadFilename("attachment; filename*=UTF-8'ko'%ED%95%9C%EA%B8%80.pdf"));
        assertEquals("한글 a+b.pdf", downloadFilename("attachment; filename*=UTF-8''%ED%95%9C%EA%B8%80%20a+b.pdf"));
        assertEquals("한글.pdf", downloadFilename("attachment; filename=\"fallback;x.pdf\"; filename*=utf-8''%ED%95%9C%EA%B8%80.pdf"));
        assertEquals("caf\u00e9.pdf", downloadFilename("attachment; filename*=ISO-8859-1'en'caf%E9.pdf"));
        assertEquals("fallback.pdf", downloadFilename("attachment; filename*=broken; filename=\"fallback.pdf\""));
        assertNull(downloadFilename("inline"));
    }

    // ── 리셀러 웹훅 ──

    @Test
    void lookupResellerWebhook() throws Exception {
        bootpay.lookupResellerWebhook();
        assertRequest("GET", "reseller/webhook", null);
        assertNoBody();
    }

    @Test
    void updateResellerWebhook() throws Exception {
        bootpay.updateResellerWebhook("https://hook", Arrays.asList("seller.activated"), true);
        assertRequest("PUT", "reseller/webhook", null);
        assertEquals(map("url", "https://hook", "events", Arrays.asList("seller.activated"), "rotate_secret", true), body());

        bootpay.updateResellerWebhook("", null);
        assertEquals(map("url", ""), body());

        lastBody = null;
        assertThrows(Exception.class, () -> bootpay.updateResellerWebhook(null, null));
        assertThrows(Exception.class, () -> bootpay.updateResellerWebhook(null, null, true));
        assertNull(lastBody, "url 이 null 이면 요청을 보내지 않아야 합니다");
    }

    // ── 알림톡 ──

    @Test
    void linkAlimtalkChannel() throws Exception {
        bootpay.linkAlimtalkChannel("ksp1", Arrays.asList("app1", "app2"));
        assertRequest("POST", "reseller/alimtalk/channel/link", null);
        assertEquals(map("ksp_id", "ksp1", "app_ids", Arrays.asList("app1", "app2")), body());
    }
}
