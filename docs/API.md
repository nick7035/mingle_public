# Mingle API · 컨트롤러 · 서비스 정리

- 인증: **세션 로그인** (JSESSIONID 쿠키). 로그인 후 `/api/**` 요청에 쿠키가 자동으로 붙는다.
- 🔓 로그인 없이 호출 가능 / 🔐 관리자(ROLE_ADMIN)만 / 표시 없음 = 로그인 필요
- 실패 응답: `{ message }` + 400 잘못된 입력 · 401 로그인 필요/실패 · 403 구독·권한 필요 · 404 없음 · 409 충돌 · 429 횟수 소진
- `Page<X>` = `{ items: [X], page, size, totalCount, hasNext }` (page는 1부터)
- 날짜(`Date`)는 JSON에서 밀리초 숫자

---

## 1. API 트리

```
Mingle REST API
│
├── 🔓 /api/auth
│   ├── POST /login                 req { email, password }                    → { userId, restored }
│   ├── POST /logout                                                           → 204
│   ├── GET  /me                                                               → { userId, email, admin }   (비로그인 401)
│   ├── GET  /nickname-check?nickname=                                         → { available, message }
│   ├── POST /signup                req SignupRequest                          → 201
│   ├── POST /signup/kakao          req SignupRequest (email·password 제외)     → 201 (가입 + 로그인)
│   └── POST /password/temp         req { email, nickname }                    → { tempPassword }
│
├── 🔓 GET  /api/interests                                                     → [ { id, name } ]
├── 🔓 POST /api/uploads/temp       multipart file                             → { tempFileName, tempUrl }
│
├── /api/profile
│   ├── GET                                                                    → ProfileResponse
│   └── PUT                         req ProfileUpdateRequest                   → 204
├── /api/profile-photos
│   ├── DELETE /{photoId}                                                      → 204
│   └── PUT    /{photoId}/primary                                              → 204
├── /api/account
│   ├── PUT    /password            req { currentPassword, newPassword, newPasswordConfirm } → 204
│   ├── PUT    /pause                                                          → 204 (휴면)
│   ├── DELETE /pause                                                          → 204 (휴면 해제)
│   └── DELETE                                                                 → 204 (탈퇴 + 로그아웃)
│
├── /api/users
│   ├── GET                                                                    → [ UserResponse ] (추천)
│   ├── GET /me                                                                → UserResponse
│   ├── GET /{userId}                                                          → UserResponse
│   ├── GET /likes?page=                                                       → Page<UserResponse> (받은 좋아요)
│   └── GET /likes/sent?page=                                                  → Page<UserResponse> (보낸 좋아요, 플래티넘)
├── /api/swipes
│   ├── POST                        req { targetId, action: LIKE|SUPER_LIKE|PASS, message? }
│   │                                                                          → { result: MATCHED|LIKED|PASSED|DUPLICATE, matched }
│   ├── DELETE /{targetId}                                                     → 204 (되돌리기)
│   └── GET    /limits                                                         → SwipeLimitsResponse
├── /api/boosts
│   ├── GET  /me                                                               → BoostStatusResponse
│   └── POST                                                                   → BoostStatusResponse
│
├── /api/matches
│   └── DELETE /{matchId}                                                      → 204 (매칭 나가기)
├── /api/chats
│   ├── GET  ?section=NEW|MESSAGES&page=                                       → Page<MatchChatResponse>
│   ├── GET  /{matchId}                                                        → { matchId, readOnly }
│   ├── GET  /{matchId}/messages?lastMessageId=                                → [ ChatMessageResponse ]
│   └── POST /{matchId}/files       multipart file                             → { url, messageType }
│
├── /api/feeds
│   ├── GET    ?page=                                                          → Page<FeedResponse>
│   ├── GET    /{feedId}                                                       → FeedResponse
│   ├── POST                        req { title, category, content, tempFileName? }             → FeedResponse
│   ├── PUT    /{feedId}            req { title, category, content, tempFileName?, removeImage } → FeedResponse
│   ├── DELETE /{feedId}                                                       → 204
│   ├── PUT    /{feedId}/like                                                  → FeedResponse (좋아요)
│   ├── DELETE /{feedId}/like                                                  → FeedResponse (취소)
│   ├── GET    /{feedId}/comments                                              → [ CommentResponse ]
│   ├── POST   /{feedId}/comments   req { content }                            → 201 CommentResponse
│   ├── PUT    /comments/{commentId} req { content }                           → CommentResponse
│   └── DELETE /comments/{commentId}                                           → 204
│
├── /api/notifications
│   ├── GET ?lastId=                                                           → [ NotificationResponse ] (안 읽은 것)
│   ├── GET /summary                                                           → { unreadChats, unseenMatches, newLikes, unreadNotifications, chatDot }
│   ├── PUT /{notificationId}/read                                             → 204
│   ├── PUT /feeds/{feedId}/read                                               → 204
│   └── PUT /likes/read                                                        → 204
│
├── /api/subscriptions
│   ├── GET  /products                                                         → [ ProductResponse ]
│   ├── GET  /me                                                               → SubscriptionResponse
│   ├── POST                        req { productId }                          → 201 SubscriptionResponse (결제)
│   └── GET  /history                                                          → [ PaymentHistoryResponse ]
│
├── /api/support
│   ├── GET  /categories                                                       → [ { code, name } ]
│   ├── GET  /tickets                                                          → [ SupportTicketResponse ]
│   └── POST /tickets               req { category, title, content }           → 201
│
└── 🔐 /api/admin
    ├── GET    /support/tickets?status=&page=                                  → Page<SupportTicketResponse>
    ├── PUT    /support/tickets/{ticketId}/answer  req { answer }              → 204
    ├── GET    /products                                                       → [ AdminProductResponse ]
    ├── PUT    /products/{productId}  req { price, durationDays, description, active }
    │                                                                            → AdminProductResponse
    ├── GET    /users?keyword=&page=                                           → Page<AdminUserResponse>
    ├── DELETE /users/{userId}                                                 → AdminUserResponse (지운 회원)
    └── POST   /rewards/weekly-feed?week=last|current                          → WeeklyFeedRewardResult
```

### 요청 / 응답 DTO 필드

```
SignupRequest          email, password, passwordConfirm, phone, nickname, birthDate("yyyy-MM-dd"), gender(MALE|FEMALE), region,
                       interestIds[], tempFileNames[], job?, height?, smokeStatus?, drinkStatus?,
                       religion?, mbti?, education?, idealType?
ProfileUpdateRequest   nickname, phone, region, interestIds[], tempFileNames[], job?, height?, smokeStatus?,
                       drinkStatus?, religion?, mbti?, education?, idealType?

ProfileResponse        userId, email, phone, status, kakaoAccount, nickname, birthDate, gender, region,
                       job, height, smokeStatus, drinkStatus, religion, mbti, education, idealType,
                       interestIds[], photos[{ id, userId, photoUrl, isPrimary, displayOrder }]
UserResponse           userId, nickname, gender, age, height, job, region, introduction, interests,
                       photoUrl, superLike, locked, likeMessage, likedAt
SwipeLimitsResponse    tier, tierName, like{ unlimited, limit, remaining, refillAt }, superLike{ … },
                       canRewind, canMessageBeforeMatch, likeMessageMaxLength
BoostStatusResponse    available, active, endsAt, limit, remaining, refillAt, durationMinutes
MatchChatResponse      matchId, userId, nickname, gender, age, height, job, region, interests, photoUrl,
                       lastMessage, lastMessageAt, unreadCount, newMatch, unseen, readOnly
ChatMessageResponse    id, matchId, senderId, messageType, content, fileUrl, isRead, createdAt
FeedResponse           id, userId, nickname, title, category, content, imageUrl, createdAt, updatedAt,
                       likeCount, liked, commentCount
CommentResponse        id, userId, nickname, content, createdAt
NotificationResponse   id, type(LIKE|MATCH|FEED|FEED_LIKE|SYSTEM), content, targetId, read, createdAt
ProductResponse        productId, name, tier, description, price, durationDays, buyable, payAmount, note
SubscriptionResponse   tier, productName, status, startDate, endDate, price, durationDays
PaymentHistoryResponse productName, amount, status, paidAt, startDate, endDate
SupportTicketResponse  id, userId, nickname, email, category, categoryName, title, content,
                       status, resolved, answer, answeredAt, createdAt
AdminUserResponse      userId, email, nickname, status, kakao, admin, lastLoginAt, createdAt
WeeklyFeedRewardResult weekStart, minLikes, winners[{ userId, likeCount }],
                       rewardedUserIds[], alreadyRewardedUserIds[], failedUserIds[]
```

### WebSocket (STOMP, 접속 `/ws-chat`)

```
├── 보내기  /app/chat/send     { matchId, messageType, content, fileUrl? }
│          /app/chat/read     { matchId }
└── 구독    /user/queue/chat             새 메시지 (ChatMessageResponse)
           /user/queue/chat-read        상대가 읽음 { matchId, readerId }
           /user/queue/chat-list        채팅 목록 갱신
           /user/queue/match-cancelled  상대가 매칭 나감
           /user/queue/like             받은 좋아요 갱신
           /user/queue/notification     토스트 { type, senderId, nickname, message, targetId }
           /user/queue/errors           처리 실패 { message }
```

### 화면 주소 (JSP, GET)

```
🔓 /login  /signup  /password/find  /signup/kakao  /login/kakao  /login/kakao/callback
   /  /users/list  /users/likes/sent  /chats  /chats/{matchId}  /feeds  /notifications
   /subscription  /profile  /support
🔐 /admin/support  /admin/users
```

---

## 2. 컨트롤러 함수 목록

### REST 컨트롤러 (`com.mingle.restcontroller`)

| 컨트롤러 | 함수 | 매핑 |
|---|---|---|
| **AuthRestController** | `login` | POST /api/auth/login |
| | `me` | GET /api/auth/me |
| | `logout` | POST /api/auth/logout |
| | `checkNickname` | GET /api/auth/nickname-check |
| | `signup` | POST /api/auth/signup |
| | `signupWithKakao` | POST /api/auth/signup/kakao |
| | `issueTempPassword` | POST /api/auth/password/temp |
| **InterestRestController** | `getInterests` | GET /api/interests |
| **UploadRestController** | `uploadTemp` | POST /api/uploads/temp |
| **ProfileRestController** | `getMyProfile` | GET /api/profile |
| | `updateProfile` | PUT /api/profile |
| **ProfilePhotoRestController** | `deletePhoto` | DELETE /api/profile-photos/{photoId} |
| | `setPrimaryPhoto` | PUT /api/profile-photos/{photoId}/primary |
| **AccountRestController** | `changePassword` | PUT /api/account/password |
| | `pause` | PUT /api/account/pause |
| | `unpause` | DELETE /api/account/pause |
| | `withdraw` | DELETE /api/account |
| **UserRestController** | `getRecommendedUsers` | GET /api/users |
| | `getMe` | GET /api/users/me |
| | `getReceivedLikes` | GET /api/users/likes |
| | `getSentLikes` | GET /api/users/likes/sent |
| | `getUser` | GET /api/users/{userId} |
| **SwipeRestController** | `swipe` | POST /api/swipes |
| | `rewind` | DELETE /api/swipes/{targetId} |
| | `getLimits` | GET /api/swipes/limits |
| **BoostRestController** | `getStatus` | GET /api/boosts/me |
| | `startBoost` | POST /api/boosts |
| **MatchRestController** | `leaveMatch` | DELETE /api/matches/{matchId} |
| **ChatRestController** | `getChats` | GET /api/chats |
| | `getChatRoom` | GET /api/chats/{matchId} |
| | `getMessages` | GET /api/chats/{matchId}/messages |
| **ChatFileRestController** | `uploadFile` | POST /api/chats/{matchId}/files |
| **FeedRestController** | `getFeeds` | GET /api/feeds |
| | `getFeed` | GET /api/feeds/{feedId} |
| | `createFeed` | POST /api/feeds |
| | `updateFeed` | PUT /api/feeds/{feedId} |
| | `deleteFeed` | DELETE /api/feeds/{feedId} |
| | `like` | PUT /api/feeds/{feedId}/like |
| | `unlike` | DELETE /api/feeds/{feedId}/like |
| | `getComments` | GET /api/feeds/{feedId}/comments |
| | `addComment` | POST /api/feeds/{feedId}/comments |
| | `updateComment` | PUT /api/feeds/comments/{commentId} |
| | `deleteComment` | DELETE /api/feeds/comments/{commentId} |
| **NotificationRestController** | `getNotifications` | GET /api/notifications |
| | `getSummary` | GET /api/notifications/summary |
| | `readNotification` | PUT /api/notifications/{notificationId}/read |
| | `readFeedNotifications` | PUT /api/notifications/feeds/{feedId}/read |
| | `readLikeNotifications` | PUT /api/notifications/likes/read |
| **SubscriptionRestController** | `getProducts` | GET /api/subscriptions/products |
| | `getMySubscription` | GET /api/subscriptions/me |
| | `pay` | POST /api/subscriptions |
| | `getPaymentHistory` | GET /api/subscriptions/history |
| **SupportTicketRestController** | `getCategories` | GET /api/support/categories |
| | `getMyTickets` | GET /api/support/tickets |
| | `createTicket` | POST /api/support/tickets |
| | `getTickets` | GET /api/admin/support/tickets |
| | `answer` | PUT /api/admin/support/tickets/{ticketId}/answer |
| **AdminUserRestController** | `getUsers` | GET /api/admin/users |
| | `deleteUser` | DELETE /api/admin/users/{userId} |
| **AdminRewardRestController** | `runWeeklyFeedReward` | POST /api/admin/rewards/weekly-feed |

### 화면 컨트롤러 (`com.mingle.controller`, JSP만 반환)

| 컨트롤러 | 함수 | 매핑 → 화면 |
|---|---|---|
| HomeController | `home` | / → redirect /users/list |
| AuthController | `loginPage` | /login |
| | `signupPage` | /signup |
| | `passwordFindPage` | /password/find |
| KakaoLoginController | `redirectToKakao` | /login/kakao → 카카오 로그인 화면 |
| | `callback` | /login/kakao/callback → 로그인 또는 /signup/kakao |
| | `signupPage` | /signup/kakao |
| UserController | `userListPage` | /users/list |
| | `sentLikesPage` | /users/likes/sent |
| ChatController | `chatListPage` | /chats |
| | `chatRoomPage` | /chats/{matchId} |
| | `oldChatListPage` · `oldChatRoomPage` | 예전 주소 /chat/list · /chat/room → 새 주소로 redirect |
| FeedController | `feedListPage` | /feeds |
| NotificationController | `notificationListPage` | /notifications |
| SubscriptionController | `subscriptionPage` | /subscription |
| ProfileController | `profilePage` | /profile |
| SupportController | `supportPage` | /support |
| | `adminSupportPage` | /admin/support |
| AdminUserController | `usersPage` | /admin/users |

### WebSocket (`com.mingle.websocket.ChatMessageController`)

| 함수 | 매핑 |
|---|---|
| `sendMessage` | /app/chat/send |
| `readMessages` | /app/chat/read |
| `handleException` | 처리 실패 → /user/queue/errors |

---

## 3. 서비스 역할

### 인증 · 계정

| 서비스 | 하는 일 | 주요 메서드 |
|---|---|---|
| **AuthService** | 이메일·비밀번호 확인, 회원가입, 카카오 로그인 판정·가입, 로그인 직후 처리(접속 기록 / 휴면·탈퇴 복구), 비밀번호 찾기, 닉네임 중복 확인 | `authenticate` `signup` `kakaoLogin` `signupWithKakao` `onLoginSuccess` `findPassword` `isNicknameAvailable` |
| **AccountService** | 휴면·해제, 탈퇴, 비밀번호 변경, 장기 미접속 자동 휴면, 복구 기간 지난 탈퇴 계정 정리(재가입 허용) | `pause` `unpause` `withdraw` `changePassword` `pauseDormantAccounts` `releaseExpiredWithdrawals` `releaseIfExpiredWithdrawal` |
| **KakaoApiClient** | 카카오 로그인 주소 만들기, 인가 코드 → 토큰 → 사용자 정보 | `authorizeUrl` `requestProfile` |
| **AdminUserService** | 관리자 회원 목록·검색, 완전 삭제(관련 데이터·파일까지) | `getUsers` `deleteUser` |

### 프로필 · 추천

| 서비스 | 하는 일 | 주요 메서드 |
|---|---|---|
| **ProfileService** | 내 프로필 조회(계정·관심사·사진), 프로필 수정 + 새 사진 등록 | `getMyProfile` `updateProfile` |
| **ProfilePhotoService** | 임시 사진을 프로필 폴더로 옮겨 등록, 삭제, 대표 지정 (최대 5장) | `addPhotos` `deletePhoto` `setPrimaryPhoto` |
| **ProfileValidator** | 가입·카카오 가입·수정 공통 입력 검사 (DB 제약 전에 안내 문구로 막음) | — |
| **InterestService** | 관심사 선택지 조회 | `getInterests` |
| **UserService** | 추천 회원, 회원 조회, 받은 좋아요, 보낸 좋아요(플래티넘), 실시간용 좋아요 카드 | `getRecommendedUsers` `getUser` `getReceivedLikes` `getSentLikes` `getReceivedLikeCard` |
| **RecommendScorer** | 추천 후보 정렬: 슈퍼 좋아요 → 부스트 → 플래티넘 → 점수(최근 접속·신규 가입·사진·관심사·날짜별 랜덤) | `rank` |
| **ImageBlurService** | 무료 회원용 흐린 사진 복사본 생성·삭제 | `getBlurredUrl` `delete` |

### 스와이프 · 매칭 · 채팅

| 서비스 | 하는 일 | 주요 메서드 |
|---|---|---|
| **SwipeService** | 좋아요·패스·슈퍼 좋아요(등급별 개수 제한, 플래티넘 메시지), 되돌리기(골드+), 남은 횟수 | `swipe` `rewind` `getLimits` |
| **BoostService** | 부스트 상태 조회·시작 (골드+, 30일 1회, 30분) | `getStatus` `startBoost` |
| **MatchService** | 채팅방 참여자·열람·전송 권한 확인, 채팅방 정보, 매칭 나가기, 채팅 목록(새 매칭 / 메시지) | `checkParticipant` `checkReadableParticipant` `checkActiveParticipant` `getChatRoom` `leaveMatch` `getMatches` `getMatchChat` |
| **ChatMessageService** | 이전 메시지 조회, 메시지 전송 + 실시간 전달, 읽음 처리 | `getMessages` `sendMessage` `readMessages` |
| **ChatFileService** | 채팅 사진·동영상 업로드 (진행 중인 매칭만) | `upload` |

### 피드 · 알림

| 서비스 | 하는 일 | 주요 메서드 |
|---|---|---|
| **FeedService** | 피드 목록·조회·작성·수정·삭제(관리자 포함), 좋아요·취소, 댓글 CRUD | `getFeeds` `getFeed` `createFeed` `updateFeed` `deleteFeed` `like` `unlike` `getComments` `addComment` `updateComment` `deleteComment` |
| **FeedRewardService** | 주간 피드 좋아요 1등 집계, 골드 7일권 지급 | `getLastWeekStart` `getThisWeekStart` `getWeeklyWinners` `rewardWinner` |
| **NotificationService** | 알림 만들기(매칭·좋아요·댓글·피드 좋아요·운영) → 알림함 저장 + 토스트, 헤더 요약, 알림함 조회, 읽음 처리 | `notifyMatch` `notifyLike` `notifyFeedComment` `notifyFeedLike` `notifySystem` `getSummary` `getUnreadNotifications` `readNotification` `readLikeNotifications` `readMatchNotifications` `readFeedNotifications` |

### 구독 · 문의 · 파일

| 서비스 | 하는 일 | 주요 메서드 |
|---|---|---|
| **SubscriptionService** | 상품 목록(구매 가능 여부·결제 금액), 내 구독·등급, 결제(업그레이드 시 기존 상품 잔여 금액 차감 후 새 기간 시작), 보상 구독 지급, 결제 내역 | `getProducts` `getMySubscription` `getCurrentTier` `getTier` `pay` `grantBonusSubscription` `getPaymentHistory` |
| **SupportTicketService** | 문의 작성, 내 문의, 관리자 목록, 답변 등록(처음 답변 시 알림) | `createTicket` `getMyTickets` `getTickets` `answer` |
| **FileStorageService** | 업로드 파일 저장(바로 / 임시 후 이동), 삭제, 파일명 검사(경로 조작 차단), 오래된 파일 찾기 | `save` `saveTemp` `moveFromTemp` `delete` `isStoredFileName` `findOlderThan` |

### 스케줄 작업 (`com.mingle.schedule`)

| 작업 | 시각 | 하는 일 |
|---|---|---|
| **AccountTask** | 매일 02:00 | 장기 미접속 회원 → 휴면 |
| | 매일 02:10 | 복구 기간(7일) 지난 탈퇴 계정 이메일 등 가림 → 재가입 허용 |
| **UploadCleanupTask** | 매일 03:00 | temp 폴더의 옮겨지지 않은 임시 파일 정리 |
| | 매일 03:30 | chat 폴더의 메시지로 남지 않은 첨부 정리 |
| | 매일 04:00 | feed 폴더의 글로 남지 않은 사진 정리 |
| **WeeklyFeedRewardTask** | 매주 월요일 00:00 | 지난주 피드 좋아요 1등에게 골드 7일권 지급 |
