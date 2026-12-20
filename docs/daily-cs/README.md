# Daily CS

## 프론트엔드

CS 화면의 HTML·JavaScript·CSS는 `ZzicGo_fe/public/daily-cs/`에서 관리합니다.
`ZzicGo_fe`에서 `npm run dev`로 실행한 후 `/cs`로 접근합니다.
관리자 미리보기는 `/daily-cs/index.html?preview=1`을 사용합니다.
`npm run build` 시 정적 파일이 배포 결과에 포함되며 별도의 복사 과정은 필요하지 않습니다.
API 주소 설정은 `ZzicGo_fe/public/daily-cs/config.js`에서 관리합니다.

## 콘텐츠 작성 템플릿

| 구분 | 템플릿 | 작성 예시 |
|---|---|---|
| 머리글 | [introduction.md](templates/introduction.md) | [introduction-example.md](templates/introduction-example.md) |
| 질문 및 답변 | [question.md](templates/question.md) | [question-example.md](templates/question-example.md), [question-example-2.md](templates/question-example-2.md) |
| 바닥글 | [review.md](templates/review.md) | [review-example.md](templates/review-example.md) |

머리글과 바닥글은 각각 `daily_cs_days.introduction`, `daily_cs_days.review`에 저장합니다.
문항의 질문과 답변은 분리하여 저장합니다. 작성 예시는 콘텐츠 형식 참고용입니다.
