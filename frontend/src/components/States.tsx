import { AlertTriangle, CheckCircle2, Inbox, Loader2 } from 'lucide-react';

export function Loading({ label = 'Loading…' }: { label?: string }) {
  return (
    <div role="status" className="flex items-center justify-center gap-2 p-8 text-muted">
      <Loader2 className="animate-spin" size={20} aria-hidden /> {label}
    </div>
  );
}

export function ErrorBox({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div role="alert" className="flex flex-wrap items-center gap-3 rounded-xl border border-red-500/40 bg-red-500/10 p-4 text-red-200">
      <AlertTriangle size={18} aria-hidden /> <span>{message}</span>
      {onRetry && <button className="btn-ghost ml-auto" onClick={onRetry}>Try again</button>}
    </div>
  );
}

export function Success({ message }: { message: string }) {
  return (
    <div role="status" className="flex items-center gap-2 rounded-xl border border-pitch/40 bg-pitch/10 p-3 text-green-200">
      <CheckCircle2 size={18} aria-hidden /> {message}
    </div>
  );
}

export function Empty({ message }: { message: string }) {
  return (
    <div className="flex flex-col items-center gap-2 p-8 text-center text-muted">
      <Inbox aria-hidden /> <p>{message}</p>
    </div>
  );
}
