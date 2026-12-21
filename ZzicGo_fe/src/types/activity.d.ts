export type ActivityKind = 'cs' | 'interview' | 'challenge';
export type ActivityDays = Record<string, ActivityKind[]>;

declare global {
  interface Window {
    ZzicGoActivity?: {
      read: () => ActivityDays;
      complete: (kind: ActivityKind) => void;
      dateKey: (date?: Date) => string;
    };
  }
}
