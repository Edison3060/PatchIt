import { useState, type FormEvent } from 'react';

export type LoginProps = {
  onSignIn: (username: string, password: string) => Promise<void>;
  onNavigateRegister?: () => void;
};

export default function Login({ onSignIn, onNavigateRegister }: LoginProps) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;
    setPending(true);
    setError('');
    try {
      await onSignIn(username.trim(), password);
      setPassword('');
    } catch {
      setError('Sign-in unsuccessful. Verify your credentials and try again.');
      setPassword('');
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="signin-title">
      <p className="eyebrow">SIGN IN</p>
      <h1 id="signin-title" className="text-lg font-semibold text-text-strong mb-1">
        Sign in to PatchIt
      </h1>
      <p className="text-sm text-text-muted mb-5">
        Use your email address (or tenant-scoped username) and password.
      </p>
      <form onSubmit={(event) => { void submit(event); }} className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5 text-xs font-medium text-text-strong">
          <label htmlFor="login-name">
            Email or tenant / account
          </label>
          <input
            id="login-name"
            name="username"
            autoComplete="username"
            placeholder="engineer@company.com"
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            required
            maxLength={254}
            className="bg-bg-canvas border border-border-default rounded-lg px-3 py-2 w-full text-sm font-normal text-text-strong"
          />
        </div>
        <div className="flex flex-col gap-1.5 text-xs font-medium text-text-strong">
          <label htmlFor="login-password">
            Password
          </label>
          <input
            id="login-password"
            name="password"
            type="password" autoComplete="current-password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            required
            className="bg-bg-canvas border border-border-default rounded-lg px-3 py-2 w-full text-sm font-normal text-text-strong"
          />
        </div>
        {error && (
          <p role="alert" className="notice-error text-sm m-0">
            {error}
          </p>
        )}
        <button
          type="submit"
          disabled={pending}
          className="w-full py-2.5 px-4 rounded-lg text-sm font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50 transition-colors"
        >
          {pending ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
      {onNavigateRegister && (
        <p className="text-xs text-text-muted text-center mt-5 mb-0">
          Need a workspace?{' '}
          <a
            href="/register"
            onClick={(e) => { e.preventDefault(); onNavigateRegister(); }}
            className="text-primary font-medium hover:underline"
          >
            Create an account
          </a>
        </p>
      )}
    </section>
  );
}
