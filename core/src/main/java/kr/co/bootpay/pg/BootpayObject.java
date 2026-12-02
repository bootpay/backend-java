package kr.co.bootpay.pg;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import kr.co.bootpay.Version;
import kr.co.bootpay.http.HttpDeleteWithBody;
import org.apache.commons.io.IOUtils;
import org.apache.http.Header;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpEntityEnclosingRequestBase;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.HttpClientBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class BootpayObject {
    public String token;
    public String application_id;
    public String private_key;
    public String client_key;
    public String secret_key;
    public String baseUrl;

    public final String DEVELOPMENT = "https://dev-api.bootpay.co.kr/v2/";
    public final String TEST = "https://test-api.bootpay.co.kr/v2/";
    public final String STAGE = "https://stage-api.bootpay.co.kr/v2/";
    public final String PRODUCTION = "https://api.bootpay.co.kr/v2/";

    // 재사용 가능한 Gson 인스턴스 (snake_case 변환)
    public static final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();

    public BootpayObject() {}
    public BootpayObject(String rest_application_id, String private_key) {
        this.application_id = rest_application_id;
        this.private_key = private_key;
        this.baseUrl = PRODUCTION;
    }

    public BootpayObject(String rest_application_id, String private_key, String devMode) {
        this.application_id = rest_application_id;
        this.private_key = private_key;
        this.baseUrl = resolveBaseUrl(devMode);
    }

    protected BootpayObject(String client_key, String secret_key, String devMode, boolean useClientKey) {
        this.client_key = client_key;
        this.secret_key = secret_key;
        this.baseUrl = resolveBaseUrl(devMode);
    }

    private String resolveBaseUrl(String devMode) {
        if("DEVELOPMENT".equalsIgnoreCase(devMode)) {
            return DEVELOPMENT;
        } else if("TEST".equalsIgnoreCase(devMode)) {
            return TEST;
        } else if("STAGE".equalsIgnoreCase(devMode)) {
            return STAGE;
        }
        return PRODUCTION;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenValue() {
        return "Bearer " + token;
    }

    public String getBasicAuthValue() {
        if (this.client_key != null && !this.client_key.isEmpty() && this.secret_key != null && !this.secret_key.isEmpty()) {
            String credentials = this.client_key + ":" + this.secret_key;
            return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        }
        return null;
    }

    /**
     * 호출 직전 인증 자격이 갖춰졌는지 검사한다.
     * - legacy: getAccessToken() 후 발급된 Bearer token 이 있어야 한다.
     * - 신규: client_key/secret_key 가 모두 세팅되어 있으면 통과 (별도 토큰 발급 불필요).
     */
    public boolean hasAuth() {
        if (this.token != null && !this.token.isEmpty()) return true;
        return getBasicAuthValue() != null;
    }

    /**
     * Validates the two supported PG credential pairs without making a network request.
     * client_key/secret_key takes precedence when both valid pairs are present.
     */
    public void validateCredentialPairs() {
        boolean hasClientKey = this.client_key != null && !this.client_key.isEmpty();
        boolean hasSecretKey = this.secret_key != null && !this.secret_key.isEmpty();
        boolean hasApplicationId = this.application_id != null && !this.application_id.isEmpty();
        boolean hasPrivateKey = this.private_key != null && !this.private_key.isEmpty();

        if (hasClientKey != hasSecretKey) {
            throw new IllegalStateException(hasClientKey
                    ? "secret_key 값이 비어있습니다. client_key와 secret_key는 함께 지정해야 합니다."
                    : "client_key 값이 비어있습니다. client_key와 secret_key는 함께 지정해야 합니다.");
        }
        if (hasApplicationId != hasPrivateKey) {
            throw new IllegalStateException(hasApplicationId
                    ? "private_key 값이 비어있습니다. application_id와 private_key는 함께 지정해야 합니다."
                    : "application_id 값이 비어있습니다. application_id와 private_key는 함께 지정해야 합니다.");
        }
    }

    /** Validates that a normal PG API request has one usable authentication mode. */
    public void requireAuthentication() {
        validateCredentialPairs();
        if (getBasicAuthValue() != null) return;
        if (this.application_id != null && !this.application_id.isEmpty()
                && this.token != null && !this.token.isEmpty()) return;
        if (this.application_id != null && !this.application_id.isEmpty()) {
            throw new IllegalStateException("legacy application_id/private_key 인증은 getAccessToken()으로 토큰을 먼저 발급해야 합니다.");
        }
        throw new IllegalStateException("인증 정보가 없습니다. client_key/secret_key 또는 application_id/private_key를 지정하세요.");
    }

    // ========================================
    // 공통 헤더 설정 메서드 (내부용)
    // ========================================
    protected void setCommonHeaders(HttpRequestBase request) {
        request.setHeader("Accept", "application/json");
        request.setHeader("Content-Type", "application/json");
        request.setHeader("Accept-Charset", "utf-8");
        request.setHeader("BOOTPAY-API-VERSION", Version.API_VERSION);
        request.setHeader("BOOTPAY-SDK-VERSION", Version.SDK_VERSION);
        request.setHeader("BOOTPAY-SDK-TYPE", Version.SDK_TYPE);
    }

    protected void setAuthHeader(HttpRequestBase request) {
        String basicAuth = getBasicAuthValue();
        if (basicAuth != null) {
            request.setHeader("Authorization", basicAuth);
        } else if (this.token != null && !this.token.isEmpty()) {
            request.setHeader("Authorization", getTokenValue());
        }
    }

    // ========================================
    // 고수준 HTTP 요청 메서드 (Service에서 사용)
    // ========================================

    /**
     * GET 요청을 실행하고 결과를 HashMap으로 반환
     * @param url 요청 URL (baseUrl 제외)
     * @return 응답 데이터 (http_status 포함)
     */
    public HashMap<String, Object> doGet(String url) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        HttpGet get = httpGet(url);
        setCommonHeaders(get);
        setAuthHeader(get);
        HttpResponse response = client.execute(get);
        return responseToJson(response);
    }

    /**
     * GET 요청을 실행 (쿼리 파라미터 포함)
     */
    public HashMap<String, Object> doGet(String url, List<NameValuePair> params) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        HttpGet get = httpGet(url, params);
        setAuthHeader(get);
        HttpResponse response = client.execute(get);
        return responseToJson(response);
    }

    /**
     * POST 요청을 실행하고 결과를 HashMap으로 반환
     * @param url 요청 URL (baseUrl 제외)
     * @param payload 요청 본문 객체 (자동으로 JSON 변환)
     * @return 응답 데이터 (http_status 포함)
     */
    public HashMap<String, Object> doPost(String url, Object payload) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        StringEntity entity = new StringEntity(gson.toJson(payload), "UTF-8");
        HttpPost post = httpPost(url, entity);
        setAuthHeader(post);
        HttpResponse response = client.execute(post);
        return responseToJson(response);
    }

    /**
     * POST 요청 (인증 없이)
     */
    public HashMap<String, Object> doPostWithoutAuth(String url, Object payload) throws Exception {
        HttpClient client = HttpClientBuilder.create().build();
        StringEntity entity = new StringEntity(gson.toJson(payload), "UTF-8");
        HttpPost post = httpPost(url, entity);
        HttpResponse response = client.execute(post);
        return responseToJson(response);
    }

    /**
     * PUT 요청을 실행하고 결과를 HashMap으로 반환
     */
    public HashMap<String, Object> doPut(String url, Object payload) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        StringEntity entity = new StringEntity(gson.toJson(payload), "UTF-8");
        HttpPut put = httpPut(url, entity);
        setCommonHeaders(put);
        setAuthHeader(put);
        HttpResponse response = client.execute(put);
        return responseToJson(response);
    }

    /**
     * DELETE 요청을 실행하고 결과를 HashMap으로 반환
     */
    public HashMap<String, Object> doDelete(String url) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        HttpDelete delete = httpDelete(url);
        setAuthHeader(delete);
        HttpResponse response = client.execute(delete);
        return responseToJson(response);
    }

    /**
     * DELETE 요청 (본문 포함)
     */
    public HashMap<String, Object> doDeleteWithBody(String url, Object payload) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        StringEntity entity = new StringEntity(gson.toJson(payload), "UTF-8");
        HttpDeleteWithBody delete = httpDeleteWithBody(url, entity);
        setAuthHeader(delete);
        HttpResponse response = client.execute(delete);
        return responseToJson(response);
    }

    /**
     * 배열 응답을 위한 GET 요청
     */
    public HashMap<String, Object> doGetArray(String url) throws Exception {
        requireAuthentication();
        HttpClient client = HttpClientBuilder.create().build();
        HttpGet get = httpGet(url);
        setCommonHeaders(get);
        setAuthHeader(get);
        HttpResponse response = client.execute(get);
        return responseToJsonArray(response);
    }

    // ========================================
    // 범용 요청기 (리셀러 API 에서 사용)
    // ========================================

    // 넘긴 키는 null 이어도 그대로 보낸다 (미지정 키는 호출 쪽 Map 에 넣지 않는다)
    private static final Gson nullKeepingGson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .serializeNulls()
            .create();

    /**
     * 메서드·쿼리·본문·추가 헤더를 지정해 요청한다.
     * GET·DELETE 는 본문을 싣지 않고, body 가 null 이면 본문 없이 보낸다.
     * 빈 본문 응답은 {@code http_status} 만 담아 돌려준다.
     */
    public HashMap<String, Object> doRequest(String method, String url, Map<String, Object> query,
                                             Object body, Map<String, String> headers) throws Exception {
        requireAuthentication();
        HttpRequestBase request = buildRequest(method, url, query, body, headers);
        HttpClient client = HttpClientBuilder.create().build();
        HttpResponse response = client.execute(request);
        int status = response.getStatusLine().getStatusCode();
        String str = response.getEntity() == null ? "" : IOUtils.toString(response.getEntity().getContent(), "UTF-8");
        return parseJsonBody(str, status);
    }

    /**
     * 파일을 내려받는다. 성공(2xx, JSON 아님)이면 {@code data}(byte[]) · {@code content_type} ·
     * {@code filename} · {@code http_status} 를, 실패면 일반 JSON 오류 맵을 돌려준다.
     * 2xx 라도 JSON 이면 오류로 본다. 오류 맵에 {@code error_code} 가 없으면 -100 을 넣는다.
     */
    public HashMap<String, Object> doDownload(String url, Map<String, Object> query) throws Exception {
        requireAuthentication();
        HttpRequestBase request = buildRequest("GET", url, query, null, null);
        request.setHeader("Accept", "*/*");
        HttpClient client = HttpClientBuilder.create().build();
        HttpResponse response = client.execute(request);
        int status = response.getStatusLine().getStatusCode();
        byte[] bytes = response.getEntity() == null ? new byte[0] : IOUtils.toByteArray(response.getEntity().getContent());
        Header ct = response.getFirstHeader("Content-Type");
        String contentType = ct == null ? null : ct.getValue();
        boolean json = contentType != null && contentType.toLowerCase().contains("json");
        if (status >= 200 && status < 300 && !json) {
            HashMap<String, Object> result = new HashMap<>();
            Header cd = response.getFirstHeader("Content-Disposition");
            result.put("http_status", status);
            result.put("data", bytes);
            result.put("content_type", contentType);
            result.put("filename", cd == null ? null : parseFilename(cd.getValue()));
            return result;
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        HashMap<String, Object> error;
        try {
            error = parseJsonBody(text, status);
        } catch (Exception e) {
            error = new HashMap<>();
            error.put("message", text);
            error.put("http_status", status);
        }
        if (!error.containsKey("error_code")) {
            error.put("error_code", -100);
            if (!error.containsKey("message")) error.put("message", text);
        }
        return error;
    }

    private HttpRequestBase buildRequest(String method, String url, Map<String, Object> query,
                                         Object body, Map<String, String> headers) throws Exception {
        URIBuilder builder = new URIBuilder(this.baseUrl + url);
        if (query != null) {
            for (Map.Entry<String, Object> e : query.entrySet()) {
                if (e.getValue() != null) builder.addParameter(e.getKey(), String.valueOf(e.getValue()));
            }
        }
        URI uri = builder.build();
        String upper = method.toUpperCase();
        HttpRequestBase request;
        if ("GET".equals(upper)) {
            request = new HttpGet(uri);
        } else if ("DELETE".equals(upper)) {
            request = new HttpDelete(uri);
        } else {
            HttpEntityEnclosingRequestBase withBody;
            if ("POST".equals(upper)) withBody = new HttpPost(uri);
            else if ("PUT".equals(upper)) withBody = new HttpPut(uri);
            else if ("PATCH".equals(upper)) withBody = new HttpPatch(uri);
            else throw new IllegalArgumentException("지원하지 않는 HTTP 메서드입니다: " + method);
            if (body != null) withBody.setEntity(new StringEntity(nullKeepingGson.toJson(body), "UTF-8"));
            request = withBody;
        }
        setCommonHeaders(request);
        setAuthHeader(request);
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                if (e.getValue() != null) request.setHeader(e.getKey(), e.getValue());
            }
        }
        return request;
    }

    private HashMap<String, Object> parseJsonBody(String str, int status) throws Exception {
        HashMap<String, Object> result;
        if (str == null || str.trim().isEmpty()) {
            result = new HashMap<>();
        } else {
            ObjectMapper mapper = new ObjectMapper();
            String trimmed = str.trim();
            if (trimmed.startsWith("[")) {
                result = wrapArray(mapper.readValue(trimmed, new TypeReference<List<Object>>() {}));
            } else {
                result = mapper.readValue(trimmed, new TypeReference<HashMap<String, Object>>() {});
                if (result == null) result = new HashMap<>();
            }
        }
        result.put("http_status", status);
        return result;
    }

    // 최상위 배열 응답을 data 로 감싼다
    private static HashMap<String, Object> wrapArray(List<?> list) {
        HashMap<String, Object> result = new HashMap<>();
        result.put("data", list == null ? new ArrayList<Object>() : list);
        return result;
    }

    // RFC 6266 · 5987 — 따옴표 문자열과 charset'lang'값 형식을 읽는다 (filename* 우선)
    static String parseFilename(String disposition) {
        if (disposition == null) return null;
        String encoded = null;
        String plain = null;
        int n = disposition.length();
        int pos = 0;
        while (pos < n) {
            int eq = pos;
            while (eq < n && disposition.charAt(eq) != '=' && disposition.charAt(eq) != ';') eq++;
            if (eq >= n || disposition.charAt(eq) == ';') {
                pos = eq + 1;
                continue;
            }
            String name = disposition.substring(pos, eq).trim().toLowerCase();
            int i = eq + 1;
            while (i < n && (disposition.charAt(i) == ' ' || disposition.charAt(i) == '\t')) i++;
            StringBuilder value = new StringBuilder();
            if (i < n && disposition.charAt(i) == '"') {
                i++;
                while (i < n && disposition.charAt(i) != '"') {
                    char c = disposition.charAt(i);
                    if (c == '\\' && i + 1 < n) c = disposition.charAt(++i);
                    value.append(c);
                    i++;
                }
                while (i < n && disposition.charAt(i) != ';') i++;
            } else {
                int start = i;
                while (i < n && disposition.charAt(i) != ';') i++;
                value.append(disposition.substring(start, i).trim());
            }
            if ("filename*".equals(name)) {
                String decoded = decodeExtValue(value.toString());
                if (decoded != null) encoded = decoded;
            } else if ("filename".equals(name)) {
                plain = value.toString();
            }
            pos = i + 1;
        }
        return encoded != null ? encoded : plain;
    }

    // charset'lang'%XX 형식을 푼다. 형식이 틀리면 null
    private static String decodeExtValue(String value) {
        int first = value.indexOf('\'');
        int second = first < 0 ? -1 : value.indexOf('\'', first + 1);
        if (second < 0) return null;
        String charset = value.substring(0, first).trim();
        String raw = value.substring(second + 1);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '%' && i + 2 < raw.length()
                    && Character.digit(raw.charAt(i + 1), 16) >= 0 && Character.digit(raw.charAt(i + 2), 16) >= 0) {
                out.write((Character.digit(raw.charAt(i + 1), 16) << 4) | Character.digit(raw.charAt(i + 2), 16));
                i += 2;
            } else {
                byte[] b = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
                out.write(b, 0, b.length);
            }
        }
        try {
            return new String(out.toByteArray(), java.nio.charset.Charset.forName(charset.isEmpty() ? "UTF-8" : charset));
        } catch (Exception e) {
            return null;
        }
    }

    // ========================================
    // 기존 메서드 (하위 호환성 유지)
    // ========================================

    public HttpGet httpGet(String url) throws Exception {
        HttpGet get = new HttpGet(this.baseUrl + url);
        URI uri = new URIBuilder(get.getURI()).build();
        get.setURI(uri);
        return get;
    }

    public HttpGet httpGet(String url, List<NameValuePair> nameValuePairList) throws Exception {
        HttpGet get = new HttpGet(this.baseUrl +url);
        setCommonHeaders(get);
        URI uri = new URIBuilder(get.getURI()).addParameters(nameValuePairList).build();
        get.setURI(uri);
        return get;
    }

    public HttpPost httpPost(String url, StringEntity entity) {
        HttpPost post = new HttpPost(this.baseUrl + url);
        setCommonHeaders(post);
        post.setEntity(entity);
        return post;
    }

    public HttpDelete httpDelete(String url) {
        HttpDelete delete = new HttpDelete(this.baseUrl + url);
        setCommonHeaders(delete);
        return delete;
    }

    public HttpDeleteWithBody httpDeleteWithBody(String url, StringEntity entity) {
        HttpDeleteWithBody delete = new HttpDeleteWithBody(this.baseUrl + url);
        setCommonHeaders(delete);
        delete.setEntity(entity);
        return delete;
    }

    public HttpPut httpPut(String url, StringEntity entity) {
        HttpPut put = new HttpPut(this.baseUrl + url);
        put.setHeader("Accept", "application/json");
        put.setHeader("Content-Type", "application/json");
        put.setHeader("Accept-Charset", "utf-8");
        put.setEntity(entity);
        return put;
    }

    public HashMap<String, Object> responseToJsonArray(HttpResponse response)  throws Exception {
        String str = IOUtils.toString(response.getEntity().getContent(), "UTF-8");

        HashMap<String, Object>  result = new HashMap<>();
        TypeReference<List<HashMap<String, Object>>> typeRef = new TypeReference<List<HashMap<String, Object>>>() {};
        ObjectMapper mapper = new ObjectMapper();
        List<HashMap<String, Object>> data;
        try {
            data = mapper.readValue(str, typeRef);
        } catch (com.fasterxml.jackson.databind.exc.MismatchedInputException notArray) {
            // 서버가 객체 형태 (오류 응답 등) 로 반환한 경우 — 그대로 노출
            TypeReference<HashMap<String, Object>> objType = new TypeReference<HashMap<String, Object>>() {};
            HashMap<String, Object> errorBody = mapper.readValue(str, objType);
            if (errorBody == null) errorBody = new HashMap<>();
            errorBody.putIfAbsent("http_status", response.getStatusLine().getStatusCode());
            return errorBody;
        }
        if(data == null) {
            data = new ArrayList<>();
        }

        result.put("http_status", response.getStatusLine().getStatusCode());
        result.put("data", data);
        return result;
    }

    public HashMap<String, Object> responseToJson(HttpResponse response)  throws Exception {
        String str = IOUtils.toString(response.getEntity().getContent(), "UTF-8");

        ObjectMapper mapper = new ObjectMapper();
        TypeReference<HashMap<String, Object>> typeRef = new TypeReference<HashMap<String, Object>>() {};
        HashMap<String, Object> result;
        try {
            result = mapper.readValue(str, typeRef);
        } catch (com.fasterxml.jackson.databind.exc.MismatchedInputException notObject) {
            // 서버가 배열을 직접 반환한 경우 (e.g. 일부 wallet 엔드포인트) — data 로 wrapping 하여 노출
            TypeReference<List<HashMap<String, Object>>> listType = new TypeReference<List<HashMap<String, Object>>>() {};
            result = wrapArray(mapper.readValue(str, listType));
        }
        if (result == null) {
            result = new HashMap<>();
        }

        result.put("http_status", response.getStatusLine().getStatusCode());
        return result;
    }


//    public HttpResponse getAccessToken() throws Exception {
//        if(this.application_id == null || this.application_id.isEmpty()) throw new Exception("application_id 값이 비어있습니다.");
//        if(this.private_key == null || this.private_key.isEmpty()) throw new Exception("private_key 값이 비어있습니다.");
//
//        Token token = new Token();
//        token.application_id = this.application_id;
//        token.private_key = this.private_key;
//
//        HttpClient client = HttpClientBuilder.create().build();
//        HttpPost post = httpPost("request/token.json", new StringEntity(new Gson().toJson(token), "UTF-8"));
//
//        HttpResponse res = client.execute(post);
//        String str = IOUtils.toString(res.getEntity().getContent(), "UTF-8");
//        ResToken resToken = new Gson().fromJson(str, ResToken.class);
//
//        System.out.println(str);
//        if(resToken.status == 200)
//            this.token = resToken.data.token;
//
//        return res;
//    }
}
