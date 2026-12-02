package kr.co.bootpay.pg.model.request;

import java.util.HashMap;
import java.util.Map;

public class Subscribe {
    public String pg; // PG사의 Alias ex) danal, kcp, inicis 등
    public String method; // 결제수단. REST 빌링키 발급은 "카드자동(REST)"
    public String orderName;
    public String subscriptionId; // 개발사에서 관리하는 고유 주문 번호

//    public String itemName; // 상품명

    public String cardNo; // 카드 일련번호
    public String cardPw; // 카드 비밀번호 앞 2자리
    public String cardIdentityNo; // 주민등록번호 또는 사업자번호
    public String cardExpireYear; // 카드 유효기간 년
    public String cardExpireMonth; // 카드 유효기간 월

    public Double price; //빌링키 발급과 동시에 첫 결제할 금액
    public Double taxFree; //빌링키 발급과 동시에 첫 결제할 비과세금액
    public Map<String, Object> metadata = new HashMap<>();
    public User user; // 구매자 정보
    public SubscribeExtra extra;

    //     계좌 자동 결제

    public String username; // 계좌주 이름 (예전 이름. identityName 이 비어 있으면 이 값을 보낸다)
    public String identityName; // 예금주 실명 (개인명 또는 회사명)
    public String identityType; // 실명 구분 personal(개인) | corporate(법인). 비우면 실명번호 자릿수로 정한다 (10자리면 법인)
    public String authType; // 출금동의 방식. 비우면 PG 에 맞게 정해진다 (효성 간편서면동의, 그 외 ARS)
    public String transferType; // 출금 방식 realtime(실시간이체) | batch(배치). 효성만 쓰고, 비우면 실시간
    public String automaticTransferUserId; // PG 회원 ID (발급되면 빌링키가 된다). 비우면 부트페이가 만들고, 이미 쓰는 ID 면 거절된다
    public String bankName; // 계좌 은행명을 입력합니다.
    public String bankAccount; // 계좌 번호를 입력합니다.
    public String identityNo; // 계좌주의 생년월일 6자리 또는 사업자번호 10자리를 입력합니다.

    public String cashReceiptType; // 현금영수증 발행 유형(소득공제 · 지출증빙). 넣으면 이 빌링키로 결제할 때마다 현금영수증이 발행된다
    public String cashReceiptIdentityNo; // 현금영수증 발행을 위한 인증번호 값 입니다. 소득공제일 경우 휴대폰번호, 지출증빙 일 경우 지출증빙 값을 입력합니다.
    public String phone; // 출금 동의 수신할 전화번호를 입력합니다.
}
