### Unreleased

#### 마켓플레이스(리셀러) API 34개 추가

리셀러 본인 키로 만든 PG 클라이언트(`Bootpay.withClientKey(...)`)에 메서드를 붙였다. 응답은 다른 PG 메서드처럼 `HashMap<String, Object>`(`http_status` 포함)다.

- 가맹점: `createSeller` · `listSellers` · `lookupSeller` · `updateSeller` · `lookupResellerMe` · `testDestroyProvider`
- 프로젝트: `listSellerApps` · `lookupSellerApp` · `createSellerApp` · `retrySellerAppCommerce` · `lookupCommerceWebhook` · `updateCommerceWebhook`
- 결제수단: `listSellerAppPaymentMethods` · `listPgs` · `updateSellerAppPaymentLock` · `updateSellerPaymentResources`(PATCH) · `lookupResellerBilling`
- 키: `listSellerAppKeyChains` · `createSellerAppKeyChain` · `revokeSellerAppKeyChain` · `listKeyChainScopes` · `reissueSellerAppKeys`
- 초대: `memberInvite`
- 온보딩: `createOnboardingSession` · `listSellerOnboardings` · `submitSellerOnboarding`(Idempotency-Key 선택) · `updateSellerOnboarding` · `createSellerFileGrant` · `listAgreements` · `listOnboardingDocuments` · `downloadOnboardingDocument`
- 웹훅 · 알림톡: `lookupResellerWebhook` · `updateResellerWebhook` · `linkAlimtalkChannel`

규칙

- GET · DELETE 는 본문을 싣지 않고 값은 쿼리로 보낸다. null · 빈 문자열 · 빈 목록인 쿼리 값은 뺀다.
- 경로에 들어가는 id 가 null · 빈 문자열 · 공백뿐이면 요청 전에 예외를 던진다.
- `Map` 으로 받는 본문은 넘긴 키만 보낸다 — 값이 null 인 키도 그대로 보낸다. 바꾸지 않을 키는 넣지 않는다.
- `downloadOnboardingDocument` 는 성공하면 `data`(byte[]) · `content_type` · `filename` 을 돌려준다. 실패는 일반 오류 맵이다 — 2xx 라도 JSON 이면 오류로 보고, `error_code` 가 없으면 -100 을 넣는다. `filename` 은 따옴표 안의 `;` 와 `filename*=UTF-8'ko'%ED%95%9C...` 처럼 언어 태그가 붙은 형식도 읽는다.
- `testDestroyProvider` 의 본문 없는 200 응답은 `http_status` 만 담은 맵으로 돌려준다.
- `BootpayObject` 에 범용 요청기 `doRequest`(메서드 · 쿼리 · 본문 · 추가 헤더) · `doDownload` 를 추가했다. 기존 `doGet` · `doPost` 등은 그대로다.

### 3.10.0

- 동작 변경: 자동이체 빌링키 발급 `Subscribe.cashReceiptType` 기본값 `"소득공제"` 를 없앴다. 서버는 빌링키에 현금영수증 유형이 있으면 그 빌링키로 결제할 때마다 현금영수증을 발행해, 지정하지 않아도 매 결제 현금영수증이 나갔다. 계속 발행하려면 값을 넣는다 (Python 2.12.0 · Ruby 3.3.0 과 같은 정정).
- 동작 변경: 청구서 발송 타입 상수를 서버 값에 맞췄다 — 알림톡 1 · 문자 2. 이전에는 SMS 1 · 알림톡 2 로 뒤바뀌어 SMS 를 고르면 알림톡이 나갔다. PUSH(4) 는 청구서 발송에 쓰이지 않아(서버가 무시) deprecated.
- 빌링키 발급 `Subscribe.method` 추가 — REST 발급은 `카드자동(REST)` 를 보내야 한다.
- 커머스 상품 `SProduct.desc`(서버가 읽는 상세) 추가. 기존 `description` 은 그대로 둔다.
- 주의(변경 없음): `SProduct` 의 숫자 · 참거짓 필드는 기본형이라 넣지 않아도 `0` · `false` 로 전송된다. 상품을 수정할 때는 바꾸지 않는 필드도 현재 값을 넣는다.

### 3.9.0

#### 엔드포인트별 BOOTPAY-ROLE 고정

인스턴스 role(`asManager()` 등)을 그대로 보내던 commerce 메서드가 manager 에서 `API_ROLE_NOT_SUPPORT`(-50) 로 막히던 문제를 고쳤다. 서버 규칙대로 role 을 고정한다.

- `user` 고정: `cart.orderPreview`, `point.*`, `order.list/detail/month`, `coupon.download`, `category.list/detail`, `orderSubscription.list/detail`, `product.list`·`products`·`detail`, `store.info/detail`, `userGroup.create/list/detail/update`, `user.*`(조회·수정·삭제·가입·로그인·세션), `invoice.list`
- `supervisor` 고정: `orderSubscription.update`, `orderSubscriptionBill.update`, `webhook.sendTest`
- `user_or_supervisor`: 인스턴스 role 이 supervisor 면 `supervisor`, 그 외(manager 포함)는 `user` — `coupon.list/available`, `orderCancel.request`, `orderSubscriptionBill.detail`
- 이미 role 을 명시하던 엔드포인트는 기존 동작을 그대로 둔다 — supervisor 인스턴스여도 바뀌지 않는다. `notice.detail`·`faq.detail`·`productQna.delete` 는 `supervisor` 를 true 로 줄 때만 supervisor(그 외 user), `orderSubscriptionBill.list` 는 user, `orderSubscriptionRequest.list/detail` 은 `projectId` 가 있을 때만 supervisor(그 외 user).
- 기존 `SDepositService.accounts(bootpay)` · `detail(bootpay, depositId)` 시그니처를 복원했다 — 멱등 키 인자를 받는 오버로드로 위임한다(직접 호출하던 코드 호환).

#### BOOTPAY-SDK-VERSION 을 SDK 버전과 일치

`Version.COMMERCE_SDK_VERSION` 을 `Version.SDK_VERSION` 과 같은 값으로 두어 헤더가 배포 버전을 보낸다(필드 이름은 유지).

#### 뱅크알람 입금대기 조회 Idempotency-Key 지정

`deposit.accounts(String idempotencyKey)`, `deposit.detail(String depositId, String idempotencyKey)` 추가. 기존 메서드는 미지정시 자동 생성.

#### 주문 발송 정보 조회·발송처리 추가 (ruby `b762095` parity)

- `order.purchases(String orderNumber)` / `order.purchases(String orderNumber, String idempotencyKey)` — `GET /v1/orders/{orderNumber}/purchases`. 발주(배송) 단위 운송장·택배사·배송추적 상태·이력을 조회한다.
- `order.updatePurchases(OrderPurchasesUpdateParams params)` — `PUT /v1/orders/{orderNumber}/purchases`. 발주 단위 상태·운송장을 갱신한다(한 번에 최대 50건, `OrderPurchaseUpdateItem` 목록). 경로 주문에 딸리지 않은 `orderPurchaseNumber` 가 섞이면 요청 전체가 `ORDER_PURCHASE_NOT_FOUND` 로 거절된다.
- 두 호출 모두 `BOOTPAY-ROLE` 은 항상 `user` 로 고정하고, `Idempotency-Key` 는 미지정시 자동 생성한다. `orderNumber`·`idempotencyKey` 는 body 에 실리지 않는다.

#### 빈 id 로 상세 메서드를 부르면 목록이 돌아오던 문제 수정 (ruby `79594ea` parity)

`order.detail("")` 처럼 id 가 비면 경로가 `orders/` 나 `orders//purchases` 가 되어 서버가 목록·다른 엔드포인트로
라우팅해 오류 없이 엉뚱한 응답이 왔다. 이제 `BootpayStoreObject.execute` 가 경로(쿼리 제외)가 비었거나 `/` 로 끝나거나
`//` 를 포함하면 요청을 보내지 않고, `responseToJsonObject`/`responseToRawObject` 가 `success=false`,
`data = { message: "요청 경로에 빈 id 가 있습니다: <경로>" }`, `error` = 같은 메시지인 응답을 돌려준다.
판정은 `BootpayStoreObject.blankPathSegment(...)` 로도 쓸 수 있다.

#### Java 8 호환 수정

`calculateTerminationFee` 의 `URLEncoder.encode(String, Charset)` — Java 10+ API — 를 Java 8 API(`URLEncoder.encode(String, "UTF-8")`)로 바꿨다. Java 8 런타임에서 `NoSuchMethodError` 가 날 수 있었다.

### 3.8.1

#### 청구서 생성 `BOOTPAY-ROLE` 을 user 로 고정 (nodejs `40b5d45` parity)

`invoice.create` 가 인스턴스 role 을 그대로 실어, manager·supervisor 로 둔 인스턴스에서 부르면
401 `API_ROLE_NOT_SUPPORT(-50)` 로 실패했다. 서버 스코프는 `user:invoice_create` 뿐이다(dev 실측: user 만 스코프 통과).
이제 list·detail·notify 와 같이 항상 `user` 로 보내고 `Idempotency-Key` 를 싣는다(미지정시 자동 생성). 인스턴스 role 은 바뀌지 않는다.

### 3.8.0

#### 뱅크알람 입금대기 API 5종 — `deposit` (NodeJS 2.15.0 parity)

가맹점 서버가 아직 입금되지 않은 주문을 등록하면, 판매자 폰의 입금 알림 중 금액·입금자명이 맞는 것을
뱅크알람이 그 주문에 연결해 입금을 확인하고 입금 웹훅으로 알린다. `BootpayStore` 와 `BootpayCommerce` 양쪽에
`deposit` 모듈로 노출된다.

- `accounts()` — `GET /v1/sdk/deposits/accounts`. 판매자 입금 계좌 목록(첫 계좌가 대표, `primary: true`).
- `webhookSecret()` — `POST /v1/sdk/deposits/webhook_secret`. 웹훅 서명 비밀값을 새로 발급한다.
  원문은 이 응답에서만 오고, 부를 때마다 바뀐다.
- `create(params)` — `POST /v1/sdk/deposits`. `merchantOrderId` · `price` · `depositor` 필수,
  `orderName` · `memo` · `buyerName` · `buyerPhone` · `buyerEmail` · `accountId` · `webhookUrl` ·
  `notify`(구매자 알림톡, 유료) 선택. 같은 `merchantOrderId` 로 금액·입금자명·계좌가 같은 재호출은 기존 주문을 돌려주고, 하나라도 다르면 `18110` 으로 거절된다.
- `detail(id)` / `cancel(id)` — `GET` · `DELETE /v1/sdk/deposits/{id}`. id 는 가맹점 주문번호 또는
  부트페이 주문번호이며 경로 구분자가 섞일 수 있어 URL 인코딩한다.
- 전부 supervisor scope(`order_deposit_*`)라 인스턴스 role 과 무관하게 `BOOTPAY-ROLE: supervisor` 로 나간다.
  `create` · `webhookSecret` · `cancel` 의 `Idempotency-Key` 는 직접 지정할 수 있고, 미지정이면 호출마다 생성한다.
- 응답 모델 `CommerceDeposit` · `DepositAccountsResponse` · `DepositWebhookSecretResponse` 와 웹훅 이벤트 상수
  `SConstant.BANK_DEPOSIT_WEBHOOK_EVENT_*`(400~407)를 추가했다.
- 와이어 테스트가 5개 경로·동사, supervisor role, 멱등 키, null 제외와 명시적 `false` 보존,
  주문번호 경로 인코딩을 고정한다.

#### 입점사 지급 요청 API 3종 — `payout` (NodeJS 2.15.0 parity)

가맹점 지정 금액(`manual`) 정산 방식의 쇼핑몰이 입점사와 지급액을 정해 지급 원장에 등록한다.
`BootpayStore` 와 `BootpayCommerce` 양쪽에 `payout` 모듈로 노출된다.

- `create(params)` — `POST /v1/sdk/payouts`. `subSellerId` · `amount` · `merchantPayoutId` 필수,
  `orderNumber` · `payoutDate`(YYYY-MM-DD) 선택. 같은 `merchantPayoutId` 재호출은 처음 항목을 돌려준다.
- `detail(id)` — `GET /v1/sdk/payouts/{id}`. id 는 `merchant_payout_id` 또는 지급 항목 id 이며 한 경로 구간으로 URL 인코딩한다.
- `list(params)` — `GET /v1/sdk/payouts`. `status` · `subSellerId` · `from` · `to` · `page` · `limit` 필터.
  응답은 전체 개수 없는 항목 배열이며 미지정 page/limit 은 서버 기본값을 사용한다.
- 전부 supervisor scope(`payout_*`)라 인스턴스 role 과 무관하게 `BOOTPAY-ROLE: supervisor` 로 나간다.
  `Idempotency-Key` 는 명시할 수 있고 미지정 시 호출마다 자동 생성한다.
- 응답 모델 `CommercePayout` 과 문자열 상태 enum, 요청 모델 `PayoutCreateParams` · `PayoutListParams` 를 추가했다.
- 메모리 mock 와이어 테스트가 세 경로의 동사·role·멱등 키·null 생략·경로/쿼리 인코딩과 bare array 역직렬화를 고정한다.

#### 상품 등록·수정·삭제·상태변경 `BOOTPAY-ROLE` manager → user (ruby SDK parity)

`product.create` · `update` · `delete` · `status` 가 `BOOTPAY-ROLE: manager` 로 나가던 것을 `user` 로 바꿨다.
서버 스코프는 `user:product_create/update/delete/status` 만 있어 manager 로 보내면 `manager:product_*` 를
찾다 401 `API_ROLE_NOT_SUPPORT(-50)` 로 막혔다. 인스턴스 role 과 무관하게 항상 `user` 로 보낸다.

#### 알림톡 웹훅 설정에 `retryCount` 추가 (ruby SDK parity)

`alimtalkWebhook.update` 에 건별 재시도 횟수를 정하는 `retryCount` 를 추가했다. `1`~`25` 만 받고 기본값은
`10`, 범위 밖이면 11304 로 거부된다. 미지정(`null`)이면 바디에서 빠져 기존 값을 그대로 유지한다.

### 3.7.0

#### 커머스 게시판 API 28종 추가 — FAQ · 공지사항 · 1:1 문의 · 상품문의 · 상품평 (ruby SDK parity)

ruby SDK 의 `faq` · `notice` · `inquiry` · `product_qna` · `product_review` 컨선을 모듈 5개로 옮겼다.
`BootpayStore` 와 `BootpayCommerce` 양쪽에 같은 이름(`faq` · `notice` · `inquiry` · `productQna` ·
`productReview`)으로 붙는다.

| 모듈 | 경로 | 메서드 |
| --- | --- | --- |
| `faq` | `/v1/faqs` | `list` · `detail` · `create` · `update` · `delete` |
| `notice` | `/v1/notices` | `list` · `detail` · `create` · `update` · `delete` |
| `inquiry` | `/v1/inquiries` | `list` · `detail` · `create` · `update` · `delete` · `answer` |
| `productQna` | `/v1/product-qnas` | `list` · `detail` · `create` · `update` · `delete` · `answer` |
| `productReview` | `/v1/reviews` | `list` · `detail` · `create` · `update` · `delete` · `reply` |

`Bootpay-Role` 은 인스턴스 설정이 아니라 파라미터의 `supervisor` 값으로 정해진다 (등록·수정·삭제·답변은 항상
`supervisor`, 작성·수정은 항상 `user`). 회원은 `userId` · `loginId` · `userJwt`(→ `Bootpay-User-JWT` 헤더)
중 하나로 지정하고, 목록의 `page` / `limit` 기본값은 ruby SDK 와 같은 1 / 20 이다. 모든 요청에
`Idempotency-Key` 를 붙이고 미지정이면 호출마다 생성한다.

> `images` 와 `inquiry.update` 의 `title` 은 **보낸 값으로 통째로 덮어쓴다** — 빈 목록은 "이미지 전부 삭제",
> `""` 는 "제목 삭제" 를 뜻하므로 그대로 전송한다. 유지하려면 `null` 로 둔다.

`productQna.delete` 의 `guestPassword` 는 URL 쿼리가 아니라 본문으로 나가고, `inquiry.delete` ·
`productReview.delete` 의 식별 값은 쿼리로 나간다 (ruby SDK 와 같다).

#### 알림톡 발송에 `webhookUrl` 추가 (ruby SDK parity)

`alimtalkSend.send` / `sendBulk` 에 건별(벌크는 요청별) 결과 웹훅 주소를 지정하는 `webhookUrl` 을 추가했다.
주면 그 요청의 발송 성공·실패·문자 대체발송·예약취소 웹훅이 **그 주소로만** 가고 프로젝트 웹훅 설정은 쓰이지 않는다.
미지정이면 바디에서 빠져 지금까지처럼 프로젝트 웹훅 설정을 따른다.

`https` 만 허용하고 2,000자를 넘으면 3028 로 거부된다 (벌크는 요청 전체가 거부된다). 서명은 프로젝트 시크릿으로
하므로 시크릿만 필요하면 `alimtalkWebhook.rotateSecret()` 으로 설정 없이 발급받을 수 있다.

> ⚠️ 같은 `refId` 로 이미 접수·성공한 건을 다시 요청하면 기존 접수가 그대로 돌아와 새 주소는 무시된다.

#### 알림톡 API 를 메시지 호스트로 전환 (ruby SDK parity)

`alimtalk/*` 경로는 이제 커머스 API(`api.bootapi.com/v1`)가 아니라 메시지 API 가 받는다 (경로에 `/v1` 없음).
경로·파라미터·응답은 그대로이고 호스트만 다르다. 옛 주소(`/v1/alimtalk/*`)는 410 으로 응답한다.

| 환경 | 알림톡 기본 주소 |
|---|---|
| development | `https://dev-m.bootapi.com/` |
| stage | `https://stage-m.bootapi.com/` |
| production | `https://message.bootapi.com/` |

`BootpayStoreObject.resolveUrl` 이 경로로 호스트를 가르므로 알림톡 모듈의 호출 방식은 바뀌지 않는다.
주소를 바꿔야 하면 `setMessageApiUrl(url)` (또는 `messageBaseUrl` 필드)을 쓴다. 그 외 API 는 기존 `baseUrl` 그대로다.

#### 현금영수증 선택값을 필수로 막던 검사 제거

`cash.requestByBootpay`(결제건 발행)가 `username` · `phone` 이 비면, `cash.cancel` · `cash.cancelByBootpay` 가
`cancelUsername` · `cancelMessage` 가 비면 요청 전에 예외를 던졌다. 네 값 모두 API 스펙상 선택값이고 NodeJS 는
검사하지 않는다 (앞의 둘은 3.0.4 `667f912` 에서 들어온 회귀). 필수 검사를 걷어냈다 — 값을 넘기던 호출은 그대로 동작한다.

#### `BootpayResponse.getDataList()` 추가 — 배열 응답

통일 응답 `BootpayResponse` 의 `getData()` 는 맵이라, 최상위가 배열인 응답(카테고리 목록, `alimtalkSender.categories()` 등)에서
비어 있었다. `getDataList()` · `isDataList()` 로 목록을 꺼낸다. 기존 `getData()` 의 동작은 바뀌지 않는다.

#### `BootpayResponse.getErrorCodeString()` 추가 — 문자열 에러 코드

`getErrorCode()` 는 `Integer` 라 알림톡처럼 `"TEMPLATE_NOT_FOUND"` 같은 문자열 코드를 주는 API 에서 `null` 이었다.
`getErrorCodeString()` 은 서버가 준 코드를 형식 그대로 돌려준다 (숫자는 `"-401"`). `toString()` 도 숫자가 아니면 이 값을 보여준다.
`getErrorCode()` 의 반환형·동작은 바뀌지 않는다.

### 3.6.0

#### (별건) 현금영수증 `pg` 선택값 전환 (ruby SDK parity)

`cash.request` / `requestCashReceipt` 의 `pg` 를 필수에서 선택값으로 바꿨다. 지정하지 않으면 바디에서 아예 빠지고,
서버가 해당 상점에 설정된 기본 PG사로 발행한다. 지금까지는 SDK 가 먼저 `"pg 값을 입력해주세요."` 예외를 던져
기본 PG사로 발행하는 경로 자체를 쓸 수 없었다.

`pg` 를 넘기던 기존 호출은 그대로 동작하고, `orderName` · `orderId` · `identityNo` · `cashReceiptType` 의
필수 검증도 그대로다. 결제건 발행(`cash.requestByBootpay`)은 원래부터 `pg` 가 선택값이라 변경 없다.

#### 알림톡 v1 API 35종 추가 (ruby SDK parity)

카카오 알림톡을 SDK 에서 바로 쓸 수 있도록 `/v1/alimtalk/*` 35개 엔드포인트를 모두 붙였다.
기존 `BootpayStore` 와 통일 표면 `BootpayCommerce` 양쪽에 같은 이름의 모듈 7개로 노출된다.

| 모듈 | 메서드 |
| --- | --- |
| `alimtalkSend` | `send` · `sendBulk` · `cancel` |
| `alimtalkSender` | `categories` · `otp` · `create` · `list` · `detail` · `release` · `variableExamples` |
| `alimtalkTemplate` | `list` · `create` · `detail` · `update` · `delete` · `register` · `inspect` · `export` · `image` · `highlightImage` |
| `alimtalkOfficial` | `list` · `recommend` · `detail` |
| `alimtalkMessage` | `list` · `stats` · `detail` |
| `alimtalkOptout` | `list` · `create` · `check` · `release` |
| `alimtalkWebhook` | `detail` · `update` · `test` · `rotateSecret` · `deliveries` |

⚠️ **발송 계열은 샌드박스가 없다.** `alimtalkSend.send` / `sendBulk` 는 실제로 카카오톡이 나가고 과금되며,
`alimtalkSender.otp` 는 채널 관리자폰으로 문자를 실제 발송하고, `alimtalkSender.create` 는 카카오에
발신프로필을 실제 등록한다. `alimtalkTemplate.create` 는 `register` 를 **명시적으로 `false` 로 주지 않으면
생성 즉시 대행사·카카오에 등록**된다 (되돌리려면 삭제해야 한다).

동작상 놓치기 쉬운 지점은 다음과 같다.

- **`Bootpay-Role` 은 항상 `user`** — 알림톡 스코프 키가 전부 `user:alimtalk_*` 라, 인스턴스를
  `asSupervisor()` / `asManager()` 로 두어도 알림톡 요청만은 `user` 로 나간다.
- **`Idempotency-Key` 를 싣지 않는다** — 알림톡 API 는 이 헤더를 읽지 않는다. 멱등은 발송의 `refId` 로만 성립한다.
  invoice/product 처럼 무조건 붙이면 서버가 주지 않는 보장을 주는 것처럼 보이므로 일부러 뺐다.
- **`AlimtalkSendParams.fallback` 은 미지정(`null`)과 `false` 가 다르다** — `null` 이면 프로젝트 기본값을 따르고,
  `false` 는 명시적으로 끈다. 그래서 `Boolean` 이며 `false` 는 그대로 바디에 실린다.
- **`alimtalkOfficial.list` 의 `keyword` 는 `q` 로 전송한다** — 서버가 `q` 를 먼저 보고 없을 때만 `keyword` 를 보므로
  정본 키로 보낸다.
- **`alimtalkTemplate.update` 는 부분 수정이 아니다** — 보내지 않은 필드는 `null` 로 덮어써지므로 항상 전체 필드를 보낸다.
  `storageImageUrl` 을 빈 문자열로 보내면 이미지 삭제로 처리되어 벤더에도 전달되므로, 빈 값도 그대로 전송한다.
- **`alimtalkTemplate.export` 의 기본 `format` 은 `json`** — 서버 기본은 `csv` 지만 csv 본문은 JSON 이 아니라서
  공용 응답 파싱을 통과하지 못한다. 그대로 두면 **성공한 요청이 "통신이 실패하였습니다" 로 보고**된다.
  `format = "csv"` 를 주면 파싱 없이 `{ body, content_type }` 원문을 담아 돌려준다.
- **알림톡 웹훅은 주문·구독 웹훅과 완전히 별개다** — `webhook.sendTest` 는 주문 웹훅용이고,
  `alimtalkWebhook.test` 는 알림톡 전용 URL 로 나간다. 알림톡 이벤트를 기존 주문 웹훅 URL 로 태우면
  그 수신 서버가 모르는 payload 를 받아 기존 연동이 깨진다.

`AlimtalkTemplateParams.attrs` 는 서버가 새로 받기 시작한 필드를 SDK 수정 없이 실어 보내는 탈출구다
(ruby SDK 의 `**attrs`). 이름 변환 없이 그대로 전송되며 같은 이름이 정식 필드에도 있으면 `attrs` 값이 이긴다.

#### 전송 계층 보강 (기존 경로는 그대로)

알림톡이 요구하는 두 가지 전송 형태를 기존 메서드를 건드리지 않고 별도 경로로 추가했다.

- `BootpayStoreObject.httpGetRaw` / `responseToRawObject` — JSON 이 아닌 본문(CSV 등)을 파싱하지 않고
  `{ body, content_type }` 으로 받는다. `Accept` 는 `*/*` 다.
- `BootpayStoreObject.httpPostMultipartFile` — 파일 한 개를 지정한 필드명으로 올린다.
  기존 `httpPostMultipart` 는 필드명이 `images[i]` 로 고정돼 있어 단일 `image` 필드를 요구하는
  알림톡 이미지 업로드에 쓸 수 없었다. 기존 메서드의 동작은 그대로다.

### 3.5.0

#### `product.list` 의 조회 필터를 서버 실제 계약에 맞춤

서버(`v1/products_controller#index`)가 읽는 것은 **page · limit · keyword · category_id · ex_uid · sort** 뿐인데,
``product.list()`` 은 정작 그중 `category_id` · `ex_uid` · `sort` 를 **보내지 않고**, 서버가 읽지 않는
`type` · `period_type` · `s_at` · `e_at` · `category_code` 만 보내고 있었다.
필터가 걸린 줄 알았는데 전체 목록이 돌아오는, `member_type` → `membership_type` 과 같은 조용한 실패였다.

- ``ProductListParams`` 에 **`categoryId` / `exUid` / `sort`** 추가 — 서버가 읽는 값이라 이제 실제로 필터가 걸린다.
- 서버가 읽지 않는 `type` / `period_type` / `s_at` / `e_at` / `category_code` 는 **전송은 그대로 유지**하되(기존 호출 보호) 무시된다는 경고를 문서에 달았다.
  `type` 은 서버의 상품 타입 필터가 문자열(`subscription`/`discount`/`normal`)이라 이 숫자 필드와 값 체계 자체가 다르다.
- `MallProductListParams` 의 `categoryId` / `exUid` / `sort` 는 `ProductListParams` 로 올렸다 — 상속으로 그대로 접근되므로 기존 코드는 바뀌지 않는다.
- ⚠️ `keyword` 는 **26-08-26 서버 변경부터** 실제로 적용된다 (그 이전 배포본에서는 무시된다).
  같은 라운드에서 `GET /v1/products` 의 `sort` 가 항상 무시되던 서버 버그도 함께 고쳤다 — SDK 쪽 변경은 없다.


#### 누락 파라미터 보강 (ruby SDK parity)

서버가 이미 읽고 있었지만 SDK 가 보내지 않아 쓸 수 없던 값들을 채웠다. 기존 호출의 동작은 그대로다.

- `orderSubscription.list` 에 `orderNumber` 추가 — 주문번호(`order_number`)로 구독을 역조회한다.
- `orderSubscription.update` 에 `memo` 추가 — 구독 변경이력(`SUBSCRIPTION_ACTION_UPDATE`)에 남길 변경 사유다.
- `product.products` (`MallProductListParams`) 에 `exUid` 추가 — 외부 UID(`ex_uid`)로 상품을 찾는다.
- `product.detail` 에 `userJwt` / `idempotencyKey` 오버로드 추가 — `Bootpay-User-JWT` 를 보내지 않아 회원 컨텍스트 조회가 안 되던 문제를 해소했다. 이제 `product.productDetail` 과 동작이 같다. 인자 하나짜리 `detail(productId)` 는 그대로다.
- `user.list` 의 회원등급 필터 키 정정 — 서버가 읽는 이름은 `membership_type` 인데 `member_type` 을 보내고 있어 필터가 조용히 무시됐다(에러 없이 전체 목록이 반환됨). `UserListParams.membershipType` 을 추가하고, 기존 `memberType` 은 `@Deprecated` 별칭으로 남겨 같은 키에 실어 보낸다.

#### 구독 가격 변경 · 범위로 회차조정 (ruby SDK parity)

- `orderSubscription.update` 에 `price` 추가 — 회차별 결제 금액의 **기준금액**이다. 바꾸면 결제예정(READY) 회차의 청구액이 즉시 다시 계산되고 이후 회차도 이 금액으로 만들어진다. 이미 결제된 회차는 그대로다. 0 이하는 받지 않는다. 특정 회차만 가감하려면 조정항목을 쓴다.
- `orderSubscriptionAdjustment.create` 에 회차 범위 지정 추가 (`SOrderSubscriptionAdjustment` 의 `durationFrom` / `durationTo` / `isUnlimited`).
  - `duration = 5` → 5회차 한 건만
  - `durationFrom = 3, durationTo = 7` → 3~7회차 각각 한 건씩 (총 5건)
  - `durationFrom = 3, isUnlimited = true` → 3회차부터 계약 끝까지 (레코드는 1건, `durationTo` 는 무시)
  - 상한은 계약 총회차이며, 총회차가 무제한인 계약은 60회차까지다. 이미 결제가 끝난 회차는 거절되고, 범위 중 한 회차라도 최종 금액이 음수면 전부 거절된다 (부분 반영 없음).
- `orderSubscriptionAdjustment.create` 는 회차 미지정시 `duration` 을 `1` 로 보낸다 (기준 SDK 기본값). 이전에는 primitive 기본값 `0` 이 그대로 전송됐다. `duration` 을 직접 지정한 호출(음수 `-1` 포함)의 동작은 그대로다.

#### `adjustment.create` 의 조정 유형 자동 판정 복구 (동작 변경)

`SOrderSubscriptionAdjustment.type` 이 primitive `int` 라 **미지정시에도 `"type":0` 이 항상 전송되고 있었다.** 서버는 `params[:type].present?` 로 판정하는데 Ruby 에서 `0.present?` 는 `true` 라, java SDK 사용자는 문서에 적힌 자동 판정(`price>0` → SETUP_PRICE, 아니면 PERIOD_DISCOUNT)을 한 번도 받지 못했고 정의되지 않은 유형 `0` 으로 저장돼 왔다 (유효값은 `1`·`2`·`3`·`4`·`5`·`10`·`11`).

`type` 을 지정하지 않으면 바디에서 뺀다. **`type` 을 직접 지정한 호출의 동작은 그대로다.**

⚠️ 그동안 type 미지정으로 만든 조정항목은 유형 `0` 으로 남아 있다. 이 릴리스 이후 새로 만드는 항목만 올바른 유형을 받는다.

`orderSubscriptionAdjustment.update` (PUT) 의 `adjustments` 배열도 같은 결함이 있어 함께 고쳤다. 서버는
`adj_params[:type].presence || previous_types[name]` 로 **type 미전송일 때만 기존 유형을 승계**하는데,
배열 원소마다 `"type":0` 이 실려 그 승계가 막히고 있었다 — 상품에서 온 `t:4`(주기 추가비용) 같은 유형이
회차 조정을 교체할 때마다 유실돼 `has_period_benefit` 판정이 깨졌다. 배열 원소의 `type` 도 0 이면 전송하지 않는다.

### 3.4.0

#### 인증 계약 정렬 (Server SDK 공통)

- **PG** — 완전한 `client_key`/`secret_key` 쌍이면 매 요청 `Basic` 으로, 완전한 legacy `application_id`/`private_key` 쌍이면 `request/token` 발급 뒤 `Bearer` 로 인증한다. 쌍이 하나만 지정되면 네트워크 요청 전에 거절한다.
- **Commerce** — legacy 인증은 지원하지 않고 `client_key`/`secret_key` `Basic` 만 쓴다. 저장된 Commerce 토큰은 기존 API 호환을 위해 유지하되 일반 요청의 `Authorization` 을 `Bearer` 로 바꾸지 않는다 (v3.3.0 과 동일한 동작).
- Commerce 서비스 109개 실행 지점을 공통 Basic 인증 경로로 통합하고, 토큰 선행 조건 101곳을 ck/sk 검증으로 정정했다.
- `STokenResponse` 가 `expired_at` 을 파싱한다. `STokenService` 는 Basic 자격증명과 토큰 바디를 함께 보낸다 — 이전에는 바디가 `{}` 였다.

#### Commerce 최상위 배열 응답 파싱 (버그 수정)

- 일부 엔드포인트(`GET /v1/categories` 등)는 객체가 아니라 최상위 JSON 배열을 내려준다. `HashMap` 파싱만 시도해 `MismatchedInputException` 이 나고 `data:null` 로 끝나던 문제를 폴백으로 해소했다.
- `BootpayStoreResponse` 에 `getDataList()` / `isDataList()` / `getRawData()` 추가. 기존 `getData()` 의 시그니처·동작은 그대로다.

검증: `./gradlew :core:test --rerun-tasks` → 212 tests, 0 failures, 0 errors, 84 skipped.

### 3.3.0

PG 와 Commerce 의 코드 스타일 통일 + Commerce 청구서/인증 정합성. **기존 표면은 그대로 동작한다.**

#### 통일 API (신규 표면)

- 공통 타입 추가 (`kr.co.bootpay.common`)
  - `BootpayMode` — 환경 enum (DEVELOPMENT / TEST / STAGE / PRODUCTION, 기본 PRODUCTION). 기존 `String devMode` 대체.
  - `BootpayRole` — Commerce `BOOTPAY-ROLE` 헤더 enum (user / manager / partner / vendor / supervisor).
  - `BootpayResponse` — PG/Commerce 공용 응답. `isSuccess()` / `getData()` / `getErrorCode()` / `getMessage()` / `asMap()`. `getData()` 는 응답 본문만 담고 `http_status` 를 제외한다.
- 생성 방식 통일 — `Bootpay.builder()`, `BootpayCommerce.builder()`
  - PG 는 client_key/secret_key 와 application_id/private_key 를 같은 빌더로 생성. 키가 짝을 이루지 않으면 `build()` 에서 즉시 `IllegalStateException`.
  - Commerce 는 `TokenPayload` 래퍼 없이 `clientKey`/`secretKey` 를 직접 지정.
  - 환경 문자열 오타로 Commerce baseUrl 이 null 로 남던 문제 해소.
- PG 모듈 표면 추가 — `bootpay.payment` / `billing` / `auth` / `cash` / `escrow` / `user` / `wallet`. 기존 평면 메서드 31개와 **동일한 HTTP 요청**을 만든다 (테스트로 전수 대조).
- Commerce 진입점 추가 — `BootpayCommerce`. `BootpayStore` 를 상속하지 않고 위임하므로 기존 타입 계층에 영향이 없다. `unwrap()` 으로 내부 인스턴스 접근 가능.
  - 이름 정리: `userLogin`→`mallLogin`, `userSession`→`mallSession`, `userLogout`→`mallLogout`, `userJoin`→`mallJoin`, `userJoinCheck`→`mallJoinCheck`, `product.products`→`product.mallList`, `product.productDetail`→`product.mallDetail`.
  - 중복 별칭 정리: `mallSetting.getMallSetting`/`updateMallSetting` 은 `detail`/`update` 하나로 노출.
  - `subscriptionSetting` 모듈 노출 — 기존 `BootpayStore` 에는 배선 누락으로 도달할 수 없었다.
- 토큰 발급 이름 통일 — 양쪽 모두 `issueAccessToken()` 이 `BootpayResponse` 를 반환. 기존 `getAccessToken()` 은 그대로 유지.

#### Commerce 인증 — 이번 릴리스에서는 바꾸지 않는다

Commerce 는 계속 client_key/secret_key 의 `Basic` 으로 인증한다. **v3.2.0 과 동일하며 기존 코드의 동작 변화가 없다.**

작업 도중 기준 SDK(NodeJS · Ruby)의 "토큰이 있으면 Bearer" 규칙으로 전환했다가 되돌렸다. 이유는 다음과 같다.

- 전환 근거로 삼았던 "Go / Python / PHP / .NET 도 Bearer" 가 사실이 아니었다. 넷 다 **항상 Basic** 이고 토큰 필드를 읽지 않는다. Java 가 맞춰야 할 다수파는 Basic 쪽이었다.
- Java 는 Commerce 토큰의 만료 시각을 알 수단이 없다. 서버가 내려주는 `expired_at` 을 `STokenResponse` 가 파싱하지 않고, `expire_in` 은 PG 형식이라 Commerce 응답에서 항상 0 이다.
- 401 폴백도 자동 재발급도 없어, 토큰 30분 만료 후 복구 수단 없이 인증이 끊긴다. 모든 Commerce 서비스가 토큰을 요구하므로 이 영향은 기존 사용자 전원에게 미쳤을 것이다.

Bearer 전환은 `expired_at` 파싱 · 만료 기반 자동 재발급 · 401 시 Basic 폴백을 함께 갖춰 **다음 버전에서** 진행한다.

#### Commerce scope(BOOTPAY-ROLE) 정합성 (동작 변경)

- supervisor / manager scope 가 필요한 11개 엔드포인트가 `BOOTPAY-ROLE: user` 로 나가고 있었다. 서버(`scope_invalid!`)가 요구하는 scope 와 맞춘다.
  - `orderSubscription` — `approve` / `reject` / `terminate` / `supervisorPause` / `supervisorResume` / `supervisorTerminate` → **supervisor**
  - `category` — `create` / `update` / `delete` → **supervisor**
  - `userGroup` — `userCreate` / `userDelete` → **manager**
- 원인은 `RequestContext` 없이 2-인자 HTTP 헬퍼를 호출한 것이다. `BootpayStoreObject.role` 기본값이 `"user"` 라 컨텍스트를 넘기지 않으면 조용히 user 로 전송된다. `SCategoryService` 에는 `supervisorContext()` 헬퍼를 신설했다.
- 부수 효과로 해당 11개 호출에 `Idempotency-Key` 헤더가 자동 부착된다 (다른 supervisor 메서드·ruby SDK 와 동일 규약). 요청 경로·바디는 변경 없다.
- ⚠️ 그동안 이 API 들은 supervisor 토큰으로도 scope 오류로 거절됐다. 우회하려고 role 을 직접 조작하던 코드가 있다면 제거해도 된다.

#### Commerce 청구서

- 청구서 생성 파라미터 확장 (ruby SDK `request_checkout` parity). `SInvoice` 에 추가 — 기존 필드·시그니처는 그대로다.
  - `user` (`SInvoiceUser`) — 구매자 정보. 가입 회원이면 `userId` 만으로 충분하고, 비회원 청구서는 `membershipType = "guest"` 와 이름·연락처를 함께 지정한다.
  - `products` (`List<SInvoiceProduct>`) — 등록된 상품을 참조해 청구한다 (`invoiceItems` 는 이름·금액을 직접 적는 기존 방식으로 그대로 유지).
    - `SInvoiceProduct`: `productId` / `productOptionId` / `duration` / `quantity` / `priceAdjustments`
    - `SInvoicePriceAdjustment`: `priceAdjustmentId` / `startAt` / `endAt` / `name` / `cycles`
    - `SInvoicePriceAdjustmentCycle`: `duration` / `adjustmentType` / `name` / `value` / `minValue` / `maxValue` (`discount_percent` · `discount_price` · `setup_fee` 상수 제공)
  - `deliveryPrice`, `useNotification`, `useAutoLogin`, `usageApiUrl`, `sdk`
  - `extra` (`SInvoiceExtra`) — `separatelyConfirmed` / `createOrderImmediately`
- `invoice.create` 에 `Idempotency-Key` 헤더 부착 (ruby SDK 와 parity). `create(invoice, idempotencyKey)` 오버로드 추가. role 은 고정하지 않는다 — `setRole("supervisor")` 로 지정해 둔 호출자가 조용히 user 로 강등되지 않도록 인스턴스 role 을 그대로 쓰고, 지정이 없을 때만 `user` 가 기본값이다.

#### 브랜치 통합 (2-x-development)

- `main` 을 `2-x-development` 로 통합하고 `2-x-development` 를 기준 브랜치로 삼는다 (nodejs · ruby 와 동일).
- `orderSubscription.supervisorTerminate(orderSubscriptionId, SupervisorTerminateParams)` 추가 — 기존 `terminate(id[, reason])` 는 그대로 두고, 위약금·마지막 청구 환불액·최종 정산액·서비스 종료일·해지 기준일까지 지정할 수 있다.
- `OrderSubscriptionRequestUpdateParams` 에 정산 필드 추가 (`price` / `taxFreePrice` / `terminationFee` / `lastBillRefundPrice` / `finalFee` / `serviceEndAt`) 및 `APPROVAL_APPROVE` / `APPROVAL_REJECT` 상수. 서비스가 body 에 실어 전송하도록 배선.
- `SUserJoinService` 에 중복확인 key 상수 추가 (`EMAIL_EXIST` / `ID_EXIST` / `PHONE_EXIST` / `UID_EXIST` / `GROUP_BUSINESS_NUMBER_EXIST`).

#### 테스트

- 신규 표면과 기존 표면이 같은 요청(method / path / query / body / role 헤더)을 만드는지 대조하는 동등성 테스트 (`PgModuleParityTest`, `CommerceModuleParityTest`), 기존 표면 회귀 테스트 (`UnifiedSurfaceTest`), 인증 규칙 테스트 (`BootpayStoreObjectAuthTest`). 전부 네트워크 불필요.

### 3.2.0

NodeJS SDK 2.9.0 과 기능 동등(parity).

- PG: `lookupSequentialBillingKey(widgetKey, billingKey, userId)` 추가 — `GET subscribe/sequential_billing_key/{billing_key}?widget_key={widget_key}&user_id={user_id}` (우선순위/순차 결제 빌링키 조회).
- Commerce: 몰 설정 모듈 `mallSetting` 추가 (supervisor 전용) — `getMallSetting`/`detail`: `GET mall-setting`, `updateMallSetting`/`update`: `PUT mall-setting` (flatten 바디, null 값 미전송). `SMallSetting` pojo 에 parity 필드 추가 (`addr_1`/`addr_2`, 서버 오타 필드 `use_oder_cancel_approval` 직렬화 정정 포함).
- Commerce: `webhook.sendTest([headerContentType][, idempotencyKey])` 추가 — `POST webhook/test`.
- Commerce: 수시결제(온디맨드) charge_key 결제/해지 추가 (supervisor 전용)
  - `orderSubscription.supervisorCharge(SupervisorChargeParams)`: `POST order_subscriptions/charge` — charge_key 는 body 로만 전송 (URL/query 금지)
  - `orderSubscription.supervisorChargeRevoke(SupervisorChargeRevokeParams)`: `DELETE order_subscriptions/charge` — 해지 후 해당 키로 재결제 불가
- Commerce: V1 Mall 회원 endpoint 추가 (복수형 `users/...` 경로) — `user.userLogin`, `user.userSession`, `user.userLogout`, `user.userJoin(MallUserJoinParams)`, `user.userJoinCheck(type, pk)`, `user.uidExist(uid)`. 세션 호출은 회원 JWT 를 `Bootpay-User-JWT` 헤더로 전달 (값이 있을 때만 부착).
- Commerce: 상품 조회 Mall API — `product.products(MallProductListParams)` (`page`/`limit` 기본 1/20, `category_id`/`sort`/`user_jwt` 지원), `product.productDetail(productId, userJwt)`.
- Commerce: `product.create` 는 이미지가 없으면 JSON, 있으면 multipart 로 전송. multipart 이미지 필드를 `images[0]`, `images[1]` … 인덱싱으로 정정 (Rails 는 반복된 `images` 를 배열로 받지 않는다).
- Commerce: `orderSubscription.requestIng.purchase`(중도인수) / `requestIng.transfer`(이전·승계) 추가 — `POST order_subscriptions/requests/ing/{purchase,transfer}`.
- Commerce: 인자·요청 규약 정정
  - `invoice.list(InvoiceListParams)` 오버로드 추가 — `limit` 기본값 24, `cs_type`/`user_id`/`product_type`/`css_at`/`cse_at` 지원. 응답은 `{ list, count }` 구조 (`{ items, total }` 아님).
  - `invoice.notify` 의 sendTypes 선택화 — `notify(invoiceId)` 오버로드 추가.
  - `orderCancel` approve/reject 인자명을 `orderCancellationRequestId` 로 통일 (구 이름 `orderCancelRequestHistoryId` 도 계속 동작).
  - `orderSubscriptionAdjustment.delete` 는 대상 ID 를 query 가 아니라 body 로 전송.
  - `order.list` 에 `searchDateFrom`/`searchDateTo` 추가 (`cssAt`/`cseAt` 는 서버 별칭으로 계속 지원).
  - `orderSubscription.list` 에 `searchDateFrom`/`searchDateTo` 추가, 기존 `status` 파라미터 실제 전송 배선.
  - `orderSubscriptionRequest.list` 에 `orderSubscriptionId`/`userId`/`userGroupId` 추가, `page`/`limit` 기본 1/20.
- Commerce: 서버가 요구하는 scope 를 endpoint 별로 명시 — 상품 쓰기/그룹 한도는 `manager`, 구독 계약변경·조정항목·요청 승인·charge·mallSetting 은 `supervisor`, 나머지는 `user`. `orderSubscriptionRequest.list`/`detail` 은 `project_id` 가 있으면 `supervisor`, 없으면 `user`.
- Commerce: `Idempotency-Key` 헤더 자동 생성(UUID) 지원 — store 조회, invoice, mall 회원/상품, requests/ing, 조정항목, charge, mallSetting, webhook 등에 부착. 각 API 의 `idempotencyKey` 인자로 직접 지정 가능. `RequestContext` 에 `idempotencyKey`/`userJwt` 필드 추가.
- Commerce: `orderSubscriptionBill.list` parity — `page`/`limit` 기본 1/20 상시 전송, user scope + `Idempotency-Key` 부착 (`idempotencyKey` 필드로 직접 지정 가능).
- Commerce: `requestIng.calculateTerminationFee` 로직 결함 수정 — `order_subscription_id` 와 `order_number` 를 동시에 지정하면 둘 다 전송한다 (기존에는 `order_number` 가 조용히 유실됐다).
- Commerce: 파라미터 모델 optional 필드 추가 — `OrderSubscriptionUpdateParams` 에 `nextBillingAt`/`billingKey`/`status`/`paymentNextAt`, `OrderSubscriptionResumeParams` 에 `resumeAt`.
- 테스트: 라이브 테스트 env 게이트 도입 — `BOOTPAY_ENV=development` 또는 로컬 base URL 오버라이드(`BOOTPAY_PG_BASE_URL`/`BOOTPAY_COMMERCE_BASE_URL`)가 없으면 라이브 테스트를 skip 하여 production 실서버 호출을 차단.

### 3.1.0
- 인증: client_key/secret_key Basic Auth 지원 (PG + Commerce 공통).
  - 기존 application_id/private_key Bearer 방식 하위 호환 유지.
  - PG: `Bootpay.withClientKey(clientKey, secretKey [, devMode])` 팩토리 추가.
    - ck/sk 모드에서는 매 요청 자동 Basic Auth 헤더 부착 — `getAccessToken()` 은 합성 응답을 반환하며 `request/token` 호출이 발생하지 않음.
    - 한쪽만 지정 + legacy 키도 없으면 검증 실패.
  - Commerce: `BootpayStore` 의 모든 호출이 `tokenPayload` 의 ck/sk 로 Basic Auth 사용.
  - `BootpayObject.hasAuth()` / `getBasicAuthValue()` 헬퍼 추가 — 서비스 계층의 인증 전제 검사를 통합.
- Wallet API (`requestWalletPayment`, `WalletPayment`) `@Deprecated` 표시 — 다음 메이저 버전에서 제거 예정.
- `ResDefault.http_status`, `BootpayStoreResponse.getHttpStatus()` `@Deprecated` 표시 — 다음 메이저 버전에서 제거 예정 (성공 여부는 `error_code == 0` / `isSuccess()`).
- 응답 파싱 견고성 개선:
  - `responseToJsonArray` — 서버가 객체로 답해도 그대로 노출 (e.g. lookup/order 오류 응답).
  - `responseToJson` — 서버가 배열로 답해도 `data` 로 wrapping (e.g. wallet 목록).
  - `STokenService` — 응답 스트림 1회 read 로 통합 (이중 read 시 closed-stream 예외 수정).
- 테스트 인프라: `.env` / `BOOTPAY_AUTH_MODE=new|legacy` / `BOOTPAY_ENV` 토글로 ck/sk · legacy 양쪽 검증, 테스트 디렉터리 `pg/`·`commerce/` 분리.
- PG: `getReceipt(receiptId, lookupUserData)` 오버로드 추가 — NodeJS `receipt(receiptId, lookupUserData)` 와 parity. 기존 `getReceipt(receiptId)` 는 내부적으로 `lookupUserData=false` 위임 (백워드 호환).

### 3.0.5
- orderSubscription.terminate 메서드 추가 (관리자 직접 구독 해지)

### 3.0.4
- user.token API에 corporate_type, membership_type 파라미터 추가

### 3.0.3
- 내부 로직 개선

### 3.0.2
- store api 여러 기능 추가 
- 
### 3.0.1
- store api 사용법 변경
- store 주문관리 api 추가 

### 3.0.0
- store api 추가 

### 2.4.4
- bankCode 신한 추가 

### 2.4.3
- gradle 6.8 지원하도록 다시 다운그레이드 

### 2.4.2
- 지갑 조회 API 추가
 

### 2.4.0
- 지갑으로 결제 요청하기 추가 

### 2.3.3
- SDK Version 버그 패치 

### 2.3.2
- refund.bankCode 칼럼명 카멜케이스로 변경 

### 2.3.1
- 배송등록 api 필드 추가 

### 2.3.0
- 빌링키로 빌링키 조회 api 추가 

### 2.2.6
- validation message 변경 

### 2.2.4
- 계좌 자동 결제를 위한 api 추가 
- 
### 2.2.3
- java 1.8 버전으로 down 

### 2.2.2
- orderId 로 주문조회 추가 
- 본인인증 authenticate_type 필드 추가 

### 2.2.1
- 예약결제 조회 API 추가 

### 2.2.0
- json parser 교체, int가 double로 리턴되던 현상 수정 

### 2.1.4
- REST API 본인인증 추가 - 오탈자 수정 

### 2.1.3
- 2.1.3 REST API 본인인증 추가

### 2.1.2
- 2.1.1 패치는 크리티컬 에러로 패치 실패한 버전임, 에러 수정 후 재배포 

### 2.1.1
- 활성화된 결제수단 가져오기 api 추가 

### 2.1.0
- return 타입에 http_status 추가 
- 현금영수증 API 추가 

### 2.0.9
- lookupBillingKey API 추가

### 2.0.8
- escrow api support, readme update

### 2.0.7
- shipping model field added

### 2.0.6
- escrow api 업데이트

### 2.0.5
- v1 -> v2 모델 업데이트
 
### 2.0.4
- v1 -> v2 모델 업데이트

### 2.0.3
- v1 -> v2 모델 업데이트 

### 2.0.2
- 에스크로, enum 추가 

### 2.0.1
- jdk 11 -> 8로 다운그레이드 후 배포 

### 2.0.0
- bootpay api v2 배포 

### 1.0.9
- data response format이 대부분 hashmap으로 수정되었습니다.

### 1.0.8
- subscribe payload model이 수정되었습니다 

### 1.0.7
- Extra 모델이 수정되었습니다 

### 1.0.6
- 모델별로 주석이 추가되었습니다 

### 1.0.5 
- 본인인증 api data type이 application/json으로 변경되었습니다.  

### 1.0.4
- 본인인증 model이 업데이트 되었습니다

### 1.0.3
- response model이 업데이트 되었습니다 

### 1.0.2
- artifact id가 변경되었습니다 

### 1.0.1
- 예제 코드가 업데이트 되었습니다 

### 1.0.0
- first release  
