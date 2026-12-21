export type ActivityKind = 'cs' | 'interview' | 'challenge';
export type ActivityDays = Record<string, ActivityKind[]>;

declare global {
  interface Window {
    ZzicGoActivity?: {
      scope: () => string;
      read: () => ActivityDays;
      complete: (kind: ActivityKind, date?: string) => void;
      remove: (kind: ActivityKind, date?: string) => void;
      dateKey: (date?: Date) => string;
    };
  }
}
