export const members = [
  { id: 112, name: "오늘의기록", email: "today@example.com", provider: "네이버", date: "2026-12-14", status: "활동 중", color: "blue", lastLogin: "2026-12-14T17:42", studies: ["백엔드 CS 스터디", "하루 한 장 기록"] },
  { id: 111, name: "모카", email: "mocha@example.com", provider: "네이버", date: "2026-12-14", status: "활동 중", color: "violet", lastLogin: "2026-12-14T16:15", studies: ["SQL 실전 스터디"] },
  { id: 110, name: "느린토끼", email: "rabbit@example.com", provider: "카카오", date: "2026-12-14", status: "활동 중", color: "green", lastLogin: "2026-12-14T13:08", studies: [] },
  { id: 109, name: "하루한장", email: "onepic@example.com", provider: "네이버", date: "2026-12-13", status: "활동 중", color: "orange", lastLogin: "2026-12-14T09:25", studies: ["하루 한 장 기록"] },
  { id: 108, name: "초록구름", email: "cloud@example.com", provider: "네이버", date: "2026-12-13", status: "활동 중", color: "blue", lastLogin: "2026-12-13T21:10", studies: ["백엔드 CS 스터디"] },
  { id: 107, name: "별사탕", email: "star@example.com", provider: "카카오", date: "2026-12-12", status: "비활성", color: "violet", lastLogin: "2026-12-12T08:13", studies: [] },
  { id: 106, name: "여름밤", email: "summer@example.com", provider: "네이버", date: "2026-12-12", status: "활동 중", color: "green", lastLogin: "2026-12-14T12:12", studies: ["SQL 실전 스터디", "백엔드 CS 스터디"] },
  { id: 105, name: "담벼락", email: "wall@example.com", provider: "네이버", date: "2026-12-11", status: "활동 중", color: "orange", lastLogin: "2026-12-13T20:48", studies: ["하루 한 장 기록"] },
  { id: 104, name: "밤산책", email: "walk@example.com", provider: "카카오", date: "2026-12-10", status: "활동 중", color: "blue", lastLogin: "2026-12-14T07:50", studies: ["백엔드 CS 스터디"] },
  { id: 103, name: "매일조금", email: "daily@example.com", provider: "네이버", date: "2026-12-10", status: "비활성", color: "violet", lastLogin: null, studies: [] },
  { id: 102, name: "보리", email: "barley@example.com", provider: "네이버", date: "2026-12-09", status: "활동 중", color: "green", lastLogin: "2026-12-13T10:07", studies: ["SQL 실전 스터디"] },
  { id: 101, name: "제비꽃", email: "violet@example.com", provider: "네이버", date: "2026-12-08", status: "활동 중", color: "orange", lastLogin: "2026-12-12T19:34", studies: [] },
] as const;

export type AdminMember = (typeof members)[number];

export const csDays = [
  { day: 45, date: "2026-12-15", topics: "Java 메모리 모델, 인덱스, 트랜잭션", status: "예약" },
  { day: 44, date: "2026-12-14", topics: "불변 객체, HTTP 캐시, 프록시", status: "공개" },
  { day: 43, date: "2026-12-11", topics: "격리 수준, 스레드 풀, DNS", status: "공개" },
  { day: 42, date: "2026-12-10", topics: "세션, 락, JVM", status: "공개" },
  { day: 46, date: "2026-12-16", topics: "이벤트 처리, 메시지 큐", status: "작성 중" },
] as const;

export const previewDate = "2026-12-14";

const csAnswers = {
  45: [
    "Java 메모리 모델은 스레드 간 읽기·쓰기의 가시성과 순서를 정의합니다. happens-before 관계가 성립하면 이전 작업의 결과를 이후 작업에서 볼 수 있습니다.",
    "인덱스는 조회를 줄이는 데 도움이 되지만, 데이터가 변경될 때 인덱스도 갱신하므로 저장 공간과 쓰기 비용이 늘어납니다.",
    "트랜잭션은 여러 작업을 하나의 논리적 단위로 처리합니다. 실패 시 이전 상태로 되돌려 작업이 일부만 반영되는 것을 막습니다.",
  ],
  44: [
    "불변 객체는 생성 후 상태가 바뀌지 않습니다. 가변 컬렉션을 받는 생성자에서는 방어적 복사를 고려합니다.\n\n```java\nrecord Keywords(List<String> values) {\n    Keywords { values = List.copyOf(values); }\n}\n```",
    "`Cache-Control`은 응답을 얼마나 오래 재사용할 수 있는지 알려 줍니다. 만료되면 `ETag` 등으로 변경 여부를 확인할 수 있습니다.",
    "프록시는 요청을 대신 전달하는 중간 계층입니다. 리버스 프록시는 서버 앞에서 요청을 받아 라우팅하거나 TLS를 종료할 수 있습니다.",
  ],
  43: [
    "격리 수준은 동시에 실행되는 트랜잭션이 다른 트랜잭션의 변경을 어느 정도 볼 수 있는지 정합니다.",
    "스레드 풀은 작업에 사용할 스레드를 재사용합니다. 풀 크기와 큐 크기로 동시에 처리할 작업량을 제한할 수 있습니다.",
    "DNS는 도메인 이름에 대응하는 레코드를 조회합니다. 리졸버는 TTL에 따라 결과를 일정 시간 캐시할 수 있습니다.",
  ],
  42: [
    "세션은 요청 사이에서 로그인 상태를 유지합니다. 브라우저는 세션 식별자를 보내고 서버는 그 식별자로 세션을 조회합니다.",
    "락은 여러 실행 흐름이 같은 자원에 접근하는 순서를 제한해 동시에 상태가 바뀌는 문제를 줄입니다.",
    "JVM은 바이트코드를 실행하며, 런타임 메모리 관리와 가비지 컬렉션 등을 담당합니다.",
  ],
  46: [
    "이벤트는 이미 발생한 사실을 전달합니다. 소비자가 중복 메시지를 받을 수 있다면 같은 이벤트를 여러 번 처리해도 결과가 유지되게 설계합니다.",
    "메시지 큐는 생산자와 소비자의 처리 시점을 분리합니다. 소비자가 재시도를 수행할 때는 중복 처리 가능성도 고려합니다.",
  ],
} as const;

export function getMockQuestions(day: (typeof csDays)[number]) {
  return day.topics.split(", ").map((topic, index) => ({
    id: day.day * 10 + index + 1,
    title: topic,
    question: `## ${topic}\n**분야:** CS | **난이도:** 중급\n\n### ❓ 면접 질문\n> ${topic}의 개념과 사용 이유를 설명해 주세요.`,
    answer: `### 💡 모범 답안\n\n${csAnswers[day.day][index]}`,
  }));
}

export function getMockQuestionCount(day: (typeof csDays)[number]) {
  return csAnswers[day.day].length;
}
