package kr.co.bootpay.pg;

import kr.co.bootpay.common.BootpayResponse;
import kr.co.bootpay.pg.model.request.*;
import kr.co.bootpay.pg.model.response.ResDefault;
import kr.co.bootpay.pg.module.AuthModule;
import kr.co.bootpay.pg.module.BillingModule;
import kr.co.bootpay.pg.module.CashModule;
import kr.co.bootpay.pg.module.EscrowModule;
import kr.co.bootpay.pg.module.PaymentModule;
import kr.co.bootpay.pg.module.UserModule;
import kr.co.bootpay.pg.module.WalletModule;
import kr.co.bootpay.pg.service.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Bootpay extends BootpayObject {

    // ========================================
    // 모듈 표면 (3.3.0~) — Commerce 와 동일한 형태로 통일된 신규 API.
    // 기존의 flat 메서드(getReceipt/receiptCancel/...) 는 그대로 유지되며 아무 영향도 받지 않는다.
    // ========================================

    /** 결제 조회 / 승인 / 취소 / 링크 발급. */
    public final PaymentModule payment = new PaymentModule(this);

    /** 빌링키 발급 / 정기결제 / 예약결제. */
    public final BillingModule billing = new BillingModule(this);

    /** 본인인증. */
    public final AuthModule auth = new AuthModule(this);

    /** 현금영수증. */
    public final CashModule cash = new CashModule(this);

    /** 에스크로 배송. */
    public final EscrowModule escrow = new EscrowModule(this);

    /** 간편결제 사용자 토큰. */
    public final UserModule user = new UserModule(this);

    /**
     * 월렛.
     *
     * @deprecated wallet 엔드포인트는 폐기 예정입니다.
     */
    @Deprecated
    public final WalletModule wallet = new WalletModule(this);

    public Bootpay() { }

    public Bootpay(String restApplicationId, String privateKey) {
        super(restApplicationId, privateKey);
    }

    public Bootpay(String restApplicationId, String privateKey, String devMode) {
        super(restApplicationId, privateKey, devMode);
    }

    private Bootpay(String clientKey, String secretKey, String devMode, boolean useClientKey) {
        super(clientKey, secretKey, devMode, useClientKey);
    }

    public static Bootpay withClientKey(String clientKey, String secretKey) {
        return new Bootpay(clientKey, secretKey, "PRODUCTION", true);
    }

    public static Bootpay withClientKey(String clientKey, String secretKey, String devMode) {
        return new Bootpay(clientKey, secretKey, devMode, true);
    }

    /**
     * 생성 빌더를 반환합니다 (3.3.0~).
     *
     * <p>신규 인증과 legacy 인증을 같은 형태로 생성하며, 환경은 {@code BootpayMode} 로 지정합니다.
     * 기존의 {@link #withClientKey(String, String)} 및 생성자는 그대로 사용할 수 있습니다.</p>
     *
     * <pre>{@code
     * Bootpay bootpay = Bootpay.builder()
     *         .clientKey(clientKey)
     *         .secretKey(secretKey)
     *         .mode(BootpayMode.PRODUCTION)
     *         .build();
     * }</pre>
     *
     * @return 빌더
     */
    public static BootpayBuilder builder() {
        return new BootpayBuilder();
    }

    /**
     * 액세스 토큰을 발급합니다 (3.3.0~, 통일 응답).
     *
     * <p>{@link #getAccessToken()} 과 같은 동작이며 반환 타입만 {@link BootpayResponse} 로 통일된
     * 버전입니다. client_key/secret_key 인증에서는 매 요청에 Basic Auth 헤더가 자동으로 붙으므로
     * 호출할 필요가 없습니다.</p>
     *
     * @return 발급 결과
     * @throws Exception 통신 실패 또는 인증 정보 누락
     */
    public BootpayResponse issueAccessToken() throws Exception {
        return BootpayResponse.ofPg(TokenService.getAccessToken(this));
    }

    //token
    public HashMap<String, Object> getAccessToken() throws Exception {
        return TokenService.getAccessToken(this);
    }
    public HashMap<String, Object> lookupBillingKey(String receiptId) throws Exception {
        return BillingService.lookupBillingKey(this, receiptId);
    }

    public HashMap<String, Object> lookupBillingKeyByKey(String billingKey) throws Exception {
        return BillingService.lookupBillingKeyByKey(this, billingKey);
    }

    /**
     * 우선순위(순차) 결제 빌링키 조회
     * GET subscribe/sequential_billing_key/{billing_key}?widget_key={widget_key}&user_id={user_id}
     * @param widgetKey 위젯 키
     * @param billingKey 빌링키
     * @param userId 조회 대상 회원 ID (서버가 빌링키 소유자 검증에 사용)
     */
    public HashMap<String, Object> lookupSequentialBillingKey(String widgetKey, String billingKey, String userId) throws Exception {
        return BillingService.lookupSequentialBillingKey(this, widgetKey, billingKey, userId);
    }



    public HashMap<String, Object> lookupPaymentMethods() throws Exception {
        return SellerService.lookupPaymentMethods(this);
    }

    public HashMap<String, Object> lookupOrderId(String orderId) throws Exception {
        return PaymentService.lookupOrderId(this, orderId);
    }

    //billing
    public HashMap<String, Object> getBillingKey(Subscribe subscribeBilling) throws Exception {
        return BillingService.getBillingKey(this, subscribeBilling);
    }
    public HashMap<String, Object> requestSubscribe(SubscribePayload payload) throws Exception {
        return BillingService.requestSubscribe(this, payload);
    }
    public HashMap<String, Object> reserveSubscribe(SubscribePayload payload) throws Exception {
        return BillingService.reserveSubscribe(this, payload);
    }

    public HashMap<String, Object> reserveSubscribeLookup(String reserveId) throws Exception {
        return BillingService.reserveSubscribeLookup(this, reserveId);
    }

    public HashMap<String, Object> reserveCancelSubscribe(String reserveId) throws Exception {
        return BillingService.reserveCancelSubscribe(this, reserveId);
    }
    public HashMap<String, Object> destroyBillingKey(String billingKey) throws Exception {
        return BillingService.destroyBillingKey(this, billingKey);
    }

    //cancel
    public HashMap<String, Object> receiptCancel(Cancel cancel) throws Exception {
        return CancelService.receiptCancel(this, cancel);
    }

    //easy
    public HashMap<String, Object> getUserToken(UserToken userToken) throws Exception {
        return EasyService.getUserToken(this, userToken);
    }

    //link
    public ResDefault<String> requestLink(Payload payload) throws Exception {
        return LinkService.requestLink(this, payload);
    }

    //submit
    public HashMap<String, Object> confirm(String receiptId) throws Exception {
        return ConfirmService.confirm(this, receiptId);
    }


    //veriy
    public HashMap<String, Object> getReceipt(String receiptId) throws Exception {
        return VerificationService.receipt(this, receiptId);
    }
    public HashMap<String, Object> getReceipt(String receiptId, boolean lookupUserData) throws Exception {
        return VerificationService.receipt(this, receiptId, lookupUserData);
    }
    public HashMap<String, Object> certificate(String receiptId) throws Exception {
        return VerificationService.certificate(this, receiptId);
    }

    public HashMap<String, Object> shippingStart(Shipping shipping) throws Exception {
        return EscrowService.shippingStart(this, shipping);
    }


    //cash cancel
    public HashMap<String, Object> requestCashReceipt(CashReceipt cashReceipt) throws Exception {
        return CashService.requestCashReceipt(this, cashReceipt);
    }

    public HashMap<String, Object> requestCashReceiptCancel(Cancel cancel) throws Exception {
        return CashService.requestCashReceiptCancel(this, cancel);
    }


    public HashMap<String, Object> requestCashReceiptByBootpay(CashReceipt cashReceipt) throws Exception {
        return CashService.requestCashReceiptByBootpay(this, cashReceipt);
    }

    public HashMap<String, Object> requestCashReceiptCancelByBootpay(Cancel cancel) throws Exception {
        return CashService.requestCashReceiptCancelByBootpay(this, cancel);
    }

    public HashMap<String, Object> requestAuthentication(Authentication authentication) throws Exception {
        return AuthService.requestAuthentication(this, authentication);
    }

    public HashMap<String, Object> confirmAuthentication(String receiptId, String otp) throws Exception {
        return AuthService.confirmAuthentication(this, receiptId, otp);
    }

    public HashMap<String, Object> realarmAuthentication(String receiptId) throws Exception {
        return AuthService.realarmAuthentication(this, receiptId);
    }

    public HashMap<String, Object> getBillingKeyTransfer(Subscribe subscribe) throws Exception {
        return BillingService.getBillingKeyTransfer(this, subscribe);
    }

    public HashMap<String, Object> publishBillingKeyTransfer(String receiptId) throws Exception {
        return BillingService.publishBillingKeyTransfer(this, receiptId);
    }

    public HashMap<String, Object> lookupBillingKeyTransfer(String receiptId) throws Exception {
        return BillingService.lookupBillingKeyTransfer(this, receiptId);
    }

    // ========================================
    // 마켓플레이스(리셀러) API — 리셀러 본인 키(client_key/secret_key)로 부른다.
    // body 로 받는 Map 은 넘긴 키만 보낸다(null 값도 그대로). 바꾸지 않을 키는 넣지 않는다.
    // ========================================

    /** POST reseller/seller — 하위 가맹점 생성 (primary_key · company_name · email 필수). 타임아웃 15초 이상 권장. */
    public HashMap<String, Object> createSeller(Map<String, Object> params) throws Exception {
        return ResellerService.createSeller(this, params);
    }

    /** GET reseller/seller — 하위 가맹점 목록. */
    public HashMap<String, Object> listSellers() throws Exception {
        return ResellerService.listSellers(this, null, null);
    }

    /** GET reseller/seller?page=&amp;limit= — 하위 가맹점 목록. null 인 값은 보내지 않는다. */
    public HashMap<String, Object> listSellers(Integer page, Integer limit) throws Exception {
        return ResellerService.listSellers(this, page, limit);
    }

    /** GET reseller/seller/{provider_id} */
    public HashMap<String, Object> lookupSeller(String providerId) throws Exception {
        return ResellerService.lookupSeller(this, providerId);
    }

    /** PUT reseller/seller/{provider_id} — 넘긴 키만 바뀐다. null 이나 빈 문자열은 그 값을 비운다. */
    public HashMap<String, Object> updateSeller(String providerId, Map<String, Object> params) throws Exception {
        return ResellerService.updateSeller(this, providerId, params);
    }

    /** GET reseller/me — 리셀러 본인 계약·웹훅·키 현황. */
    public HashMap<String, Object> lookupResellerMe() throws Exception {
        return ResellerService.lookupResellerMe(this);
    }

    /** GET reseller/seller/app?provider_id= */
    public HashMap<String, Object> listSellerApps(String providerId) throws Exception {
        return ResellerService.listSellerApps(this, providerId, null, null);
    }

    /** GET reseller/seller/app?provider_id=&amp;page=&amp;limit= */
    public HashMap<String, Object> listSellerApps(String providerId, Integer page, Integer limit) throws Exception {
        return ResellerService.listSellerApps(this, providerId, page, limit);
    }

    /** GET reseller/seller/app/{app_id} */
    public HashMap<String, Object> lookupSellerApp(String appId) throws Exception {
        return ResellerService.lookupSellerApp(this, appId);
    }

    /** POST reseller/seller/app — params: name · desc · unit · real · timezone · resources (모두 선택). 타임아웃 15초 이상 권장. */
    public HashMap<String, Object> createSellerApp(String providerId, Map<String, Object> params) throws Exception {
        return ResellerService.createSellerApp(this, providerId, params);
    }

    /** PUT reseller/seller/app/commerce/{app_id} — 커머스 프로젝트 생성 재시도 (본문 없음, 멱등). */
    public HashMap<String, Object> retrySellerAppCommerce(String appId) throws Exception {
        return ResellerService.retrySellerAppCommerce(this, appId);
    }

    /** GET reseller/seller/app/commerce/{app_id}/webhook */
    public HashMap<String, Object> lookupCommerceWebhook(String appId) throws Exception {
        return ResellerService.lookupCommerceWebhook(this, appId);
    }

    /** PUT reseller/seller/app/commerce/{app_id}/webhook — url 은 항상 보낸다(빈 문자열이면 끈다). events 가 null 이면 보내지 않는다. */
    public HashMap<String, Object> updateCommerceWebhook(String appId, String url, List<String> events) throws Exception {
        return ResellerService.updateCommerceWebhook(this, appId, url, events);
    }

    /** GET reseller/seller/app/{app_id}/payment-methods */
    public HashMap<String, Object> listSellerAppPaymentMethods(String appId) throws Exception {
        return ResellerService.listSellerAppPaymentMethods(this, appId);
    }

    /** GET reseller/pgs */
    public HashMap<String, Object> listPgs() throws Exception {
        return ResellerService.listPgs(this, null);
    }

    /** GET reseller/pgs?pg= */
    public HashMap<String, Object> listPgs(String pg) throws Exception {
        return ResellerService.listPgs(this, pg);
    }

    /** PUT reseller/seller/app/{app_id}/payment-lock */
    public HashMap<String, Object> updateSellerAppPaymentLock(String appId, boolean locked) throws Exception {
        return ResellerService.updateSellerAppPaymentLock(this, appId, locked);
    }

    /** GET reseller/billing — 알림톡 이용료 잔액·대납 현황. */
    public HashMap<String, Object> lookupResellerBilling() throws Exception {
        return ResellerService.lookupResellerBilling(this, null, null, null, null);
    }

    /** GET reseller/billing?s_at=&amp;e_at=&amp;page=&amp;limit= — null 인 값은 보내지 않는다. */
    public HashMap<String, Object> lookupResellerBilling(String sAt, String eAt, Integer page, Integer limit) throws Exception {
        return ResellerService.lookupResellerBilling(this, sAt, eAt, page, limit);
    }

    /** GET reseller/seller/app/key-chain/{app_id} */
    public HashMap<String, Object> listSellerAppKeyChains(String appId) throws Exception {
        return ResellerService.listSellerAppKeyChains(this, appId);
    }

    /** POST reseller/seller/app/key-chain — target: pg · commerce. params: is_supervisor · api_scopes · expires_at (선택). */
    public HashMap<String, Object> createSellerAppKeyChain(String appId, String target, String name, Map<String, Object> params) throws Exception {
        return ResellerService.createSellerAppKeyChain(this, appId, target, name, params);
    }

    /** DELETE reseller/seller/app/key-chain/{key_chain_id}?app_id=&amp;target= */
    public HashMap<String, Object> revokeSellerAppKeyChain(String keyChainId, String appId, String target) throws Exception {
        return ResellerService.revokeSellerAppKeyChain(this, keyChainId, appId, target);
    }

    /** GET reseller/scopes?target= */
    public HashMap<String, Object> listKeyChainScopes(String target) throws Exception {
        return ResellerService.listKeyChainScopes(this, target);
    }

    /** POST reseller/seller/app/keys/reissue — 기존 키는 즉시 차단된다. */
    public HashMap<String, Object> reissueSellerAppKeys(String appId, String target) throws Exception {
        return ResellerService.reissueSellerAppKeys(this, appId, target);
    }

    /** PATCH reseller/seller/app/resource/{app_id} — 같은 pg+method 의 resource 는 통째로 덮어쓴다. */
    public HashMap<String, Object> updateSellerPaymentResources(String appId, List<Map<String, Object>> resources) throws Exception {
        return ResellerService.updateSellerPaymentResources(this, appId, resources);
    }

    /** POST reseller/invite — params: level · provider_level (선택). invite_type 은 보내지 않는다. */
    public HashMap<String, Object> memberInvite(String appId, String email, Map<String, Object> params) throws Exception {
        return ResellerService.memberInvite(this, appId, email, params);
    }

    /** POST reseller/seller/{provider_id}/onboarding/session — kind 는 pg_join. */
    public HashMap<String, Object> createOnboardingSession(String providerId, String kind, Map<String, Object> params) throws Exception {
        return ResellerService.createOnboardingSession(this, providerId, kind, params);
    }

    /** GET reseller/seller/{provider_id}/onboarding */
    public HashMap<String, Object> listSellerOnboardings(String providerId) throws Exception {
        return ResellerService.listSellerOnboardings(this, providerId, null);
    }

    /** GET reseller/seller/{provider_id}/onboarding?onboarding_id= */
    public HashMap<String, Object> listSellerOnboardings(String providerId, String onboardingId) throws Exception {
        return ResellerService.listSellerOnboardings(this, providerId, onboardingId);
    }

    /** POST reseller/seller/{provider_id}/onboarding — PG 신청서 접수. */
    public HashMap<String, Object> submitSellerOnboarding(String providerId, Map<String, Object> params) throws Exception {
        return ResellerService.submitSellerOnboarding(this, providerId, params, null);
    }

    /** POST reseller/seller/{provider_id}/onboarding — idempotencyKey 는 Idempotency-Key 헤더로 보낸다. */
    public HashMap<String, Object> submitSellerOnboarding(String providerId, Map<String, Object> params, String idempotencyKey) throws Exception {
        return ResellerService.submitSellerOnboarding(this, providerId, params, idempotencyKey);
    }

    /** PUT reseller/seller/{provider_id}/onboarding/{onboarding_id} — 넘긴 칸만 바뀐다. */
    public HashMap<String, Object> updateSellerOnboarding(String providerId, String onboardingId, Map<String, Object> params) throws Exception {
        return ResellerService.updateSellerOnboarding(this, providerId, onboardingId, params);
    }

    /** POST reseller/seller/{provider_id}/files/grant — kind 는 business_license. */
    public HashMap<String, Object> createSellerFileGrant(String providerId, String kind) throws Exception {
        return ResellerService.createSellerFileGrant(this, providerId, kind, null);
    }

    /** POST reseller/seller/{provider_id}/files/grant */
    public HashMap<String, Object> createSellerFileGrant(String providerId, String kind, String appId) throws Exception {
        return ResellerService.createSellerFileGrant(this, providerId, kind, appId);
    }

    /** GET reseller/agreements — 응답이 배열이라 data 키에 담긴다. */
    public HashMap<String, Object> listAgreements() throws Exception {
        return ResellerService.listAgreements(this, null);
    }

    /** GET reseller/agreements?codes= — codes 는 쉼표 구분. */
    public HashMap<String, Object> listAgreements(String codes) throws Exception {
        return ResellerService.listAgreements(this, codes);
    }

    /** GET reseller/seller/{provider_id}/onboarding/{onboarding_id}/documents */
    public HashMap<String, Object> listOnboardingDocuments(String providerId, String onboardingId) throws Exception {
        return ResellerService.listOnboardingDocuments(this, providerId, onboardingId);
    }

    /**
     * GET reseller/seller/{provider_id}/onboarding/{onboarding_id}/documents/{kind}
     * 성공하면 data(byte[]) · content_type · filename · http_status, 실패하면 일반 오류 맵.
     * 2xx 라도 응답이 JSON 이면 파일이 아니므로 오류 맵으로 돌려준다(data 가 byte[] 가 아니다).
     */
    public HashMap<String, Object> downloadOnboardingDocument(String providerId, String onboardingId, String kind) throws Exception {
        return ResellerService.downloadOnboardingDocument(this, providerId, onboardingId, kind);
    }

    /** GET reseller/webhook */
    public HashMap<String, Object> lookupResellerWebhook() throws Exception {
        return ResellerService.lookupResellerWebhook(this);
    }

    /** PUT reseller/webhook — 보낸 값으로 설정 전체를 바꾼다. 비밀만 교체할 때도 지금 url·events 를 함께 넘긴다. url 은 null 이면 예외(빈 문자열이면 끈다). */
    public HashMap<String, Object> updateResellerWebhook(String url, List<String> events) throws Exception {
        return ResellerService.updateResellerWebhook(this, url, events, null);
    }

    /** PUT reseller/webhook — rotateSecret 이 true 면 서명 비밀을 재발급한다. */
    public HashMap<String, Object> updateResellerWebhook(String url, List<String> events, Boolean rotateSecret) throws Exception {
        return ResellerService.updateResellerWebhook(this, url, events, rotateSecret);
    }

    /** POST reseller/alimtalk/channel/link */
    public HashMap<String, Object> linkAlimtalkChannel(String kspId, List<String> appIds) throws Exception {
        return ResellerService.linkAlimtalkChannel(this, kspId, appIds);
    }

    /** DELETE reseller/test/seller/{provider_id} — 개발 환경 전용. 성공 응답은 본문 없이 http_status 200. */
    public HashMap<String, Object> testDestroyProvider(String providerId) throws Exception {
        return ResellerService.testDestroyProvider(this, providerId);
    }

    //wallet
    /**
     * @deprecated 다음 메이저 버전에서 제거 예정. wallet 엔드포인트는 폐기 예정이며,
     * 결제는 Request::PaymentController#create 의 wallet_id + user_token 으로 처리됩니다.
     */
    @Deprecated
    public HashMap<String, Object> getUserWallets(String userId, boolean sandbox) throws Exception {
        return WalletService.getUserWallets(this, userId, sandbox);
    }

    /**
     * @deprecated 다음 메이저 버전에서 제거 예정. wallet 엔드포인트는 폐기 예정이며,
     * 결제는 wallet_id + user_token 흐름으로 전환하세요.
     */
    @Deprecated
    public HashMap<String, Object> requestWalletPayment(WalletPayment walletPayment) throws Exception {
        return WalletService.requestWalletPayment(this, walletPayment);
    }
}
