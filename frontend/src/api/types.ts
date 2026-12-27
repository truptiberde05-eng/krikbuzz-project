export interface User { id: number; username: string; email: string; role: 'FAN' | 'ADMIN' }
export interface AuthResponse { token: string; user: User }
export interface Batter { name: string; runs: number; balls: number; fours: number; sixes: number; out: boolean }
export interface Bowler { name: string; overs: string; runs: number; wickets: number }
export interface Innings {
  number: number; battingTeam: string; runs: number; wickets: number; overs: string; runRate: number;
  extras: number; target: number | null; requiredRunRate: number | null; batters: Batter[]; bowlers: Bowler[];
}
export interface Match {
  id: string; title: string; teamA: string; teamB: string; venue: string;
  status: 'UPCOMING' | 'LIVE' | 'COMPLETED'; oversLimit: number; lastSeq: number; resetSeq: number;
  currentInnings: number; innings: Innings[]; striker: Batter; nonStriker: Batter; bowler: Bowler | null;
  freeHit: boolean; openPredictionOver: number; result: string | null; simulating: boolean;
}
export interface Ball {
  seq: number; innings: number; overNumber: number; ballInOver: number; label: string; striker: string;
  nonStriker: string; bowler: string; runsBat: number; extraType: string; extraRuns: number; wicketType: string;
  dismissed: string | null; freeHit: boolean; commentary: string | null; commentarySource: string | null;
}
export type Bucket = '0-5' | '6-10' | '11+';
export interface Summary { innings: number; battingTeam: string; highlights: string[]; source: string }
export interface Prediction {
  id: number; matchId: string; innings: number; overNumber: number; bucket: Bucket;
  settled: boolean; points: number; actualRuns: number | null;
}
export interface LeaderboardRow { rank: number; userId: number; username: string; points: number; predictions: number; exactHits: number; accuracy: number }
export interface ChatMessage { id: number; username: string; message: string; createdAt: string }
export interface Answer { question: string; answer: string; source: 'GROQ' | 'DATABASE'; facts: string[] }
export type SocketMessage =
  | { type: 'hello'; lastSeq: number; resetSeq: number; match: Match }
  | { type: 'ball'; seq: number; ball: Ball }
  | { type: 'score'; match: Match }
  | { type: 'commentary'; seq: number; commentary: string; source: string }
  | { type: 'chat'; message: ChatMessage }
  | { type: 'chat_removed'; id: number }
  | { type: 'reset'; resetSeq: number; match: Match };
