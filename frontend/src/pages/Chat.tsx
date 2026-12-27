import { useEffect, useRef } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router-dom';
import { Send } from 'lucide-react';
import type { ChatMessage } from '../api/types';
import { useRequest } from '../hooks/useRequest';
import { useAppSelector } from '../store';
import { useMatch } from './MatchCentre';
import { Empty, ErrorBox } from '../components/States';

export default function Chat() {
  const { match } = useMatch();
  const user = useAppSelector((s) => s.auth.user);
  const messages = useAppSelector((s) => s.live.chat);
  const { data, loading, error, run } = useRequest<ChatMessage>(`chat:${match.id}`, 'sendChat');
  const { register, handleSubmit, reset } = useForm<{ message: string }>();
  const { run: hide, error: hideError } = useRequest<void>(`hide:${match.id}`, 'hideChat');
  const list = useRef<HTMLUListElement>(null);

  useEffect(() => { if (list.current) list.current.scrollTop = list.current.scrollHeight; }, [messages.length]);
  // Clear the box only after the server accepted the message.
  useEffect(() => { if (data) reset(); }, [data, reset]);

  return (
    <div className="card space-y-3">
      <ul ref={list} className="h-80 space-y-2 overflow-y-auto" aria-live="polite">
        {messages.length === 0 && <li><Empty message="Quiet in here. Say something!" /></li>}
        {messages.map((m) => (
          <li key={m.id} className="animate-in">
            <span className="font-semibold text-pitch">{m.username}</span> <span className="break-words">{m.message}</span>
            {user?.role === 'ADMIN' && (
              <button type="button" className="ml-2 text-xs text-red-300 underline" aria-label={`Remove message from ${m.username}`}
                onClick={() => hide(match.id, m.id)}>Remove</button>
            )}
          </li>
        ))}
      </ul>
      {error && <ErrorBox message={error} />}
      {hideError && <ErrorBox message={hideError} />}
      {user ? (
        <form className="flex gap-2" onSubmit={handleSubmit(({ message }) => message.trim() && run(match.id, message))}>
          <input className="input" maxLength={280} placeholder="Say something (5 messages per 10 seconds)" aria-label="Chat message"
            {...register('message', { required: true })} />
          <button className="btn" disabled={loading} aria-label="Send"><Send size={18} aria-hidden /></button>
        </form>
      ) : <p><Link className="text-pitch" to="/login">Log in</Link> to join the chat.</p>}
    </div>
  );
}
