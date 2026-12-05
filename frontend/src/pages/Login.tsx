import { useState, type FormEvent } from 'react';

export type LoginProps = {
  onSignIn: (username: string, password: string) => Promise<void>;
};

export default function Login({ onSignIn }: LoginProps) {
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

  return <section className="status" aria-labelledby="signin-title">
    <h1 id="signin-title">Sign in</h1>
    <p>Use the tenant-scoped account provided by your administrator.</p>
    <form onSubmit={(event) => { void submit(event); }}>
      <label htmlFor="login-name">Tenant / account</label>
      <input id="login-name" name="username" autoComplete="username" value={username}
        onChange={(event) => setUsername(event.target.value)} required maxLength={185} />
      <label htmlFor="login-password">Password</label>
      <input id="login-password" name="password" type="password" autoComplete="current-password"
        value={password} onChange={(event) => setPassword(event.target.value)} required />
      {error && <p role="alert">{error}</p>}
      <button type="submit" disabled={pending}>{pending ? 'Signing in…' : 'Sign in'}</button>
    </form>
  </section>;
}
