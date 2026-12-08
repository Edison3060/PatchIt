import { useState, type FormEvent } from 'react';

type Props = {
  onRegister: (payload: {
    email: string;
    password: string;
    displayName?: string;
    organizationName?: string;
  }) => Promise<void>;
  onNavigateLogin: () => void;
};

export default function Register({ onRegister, onNavigateLogin }: Props) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [organizationName, setOrganizationName] = useState('');
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;
    setPending(true);
    setError('');
    try {
      await onRegister({
        email: email.trim(),
        password,
        displayName: displayName.trim() || undefined,
        organizationName: organizationName.trim() || undefined,
      });
      setPassword('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create account.');
      setPassword('');
    } finally {
      setPending(false);
    }
  }

  const inputClass =
    'bg-bg-canvas border border-border-default rounded-lg px-3.5 py-2.5 w-full text-sm text-text-strong placeholder:text-text-faint focus:outline-none focus:ring-2 focus:ring-primary focus:border-primary transition-colors';

  return (
    <>
      <section
        className="bg-bg-card rounded-xl shadow-sm border border-border-default p-6 md:p-8"
        aria-labelledby="register-title"
      >
        <form onSubmit={(e) => { void submit(e); }} className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="reg-email" className="text-sm font-medium text-text-strong">
              Work email
            </label>
            <input
              id="reg-email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="engineer@company.com"
              className={inputClass}
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="reg-password" className="text-sm font-medium text-text-strong">
              Password <span className="text-text-muted font-normal">(min 12 characters)</span>
            </label>
            <input
              id="reg-password"
              type="password"
              autoComplete="new-password"
              required
              minLength={12}
              maxLength={128}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className={inputClass}
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="reg-name" className="text-sm font-medium text-text-strong">
              Display name <span className="text-text-muted font-normal">(optional)</span>
            </label>
            <input
              id="reg-name"
              type="text"
              maxLength={120}
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              placeholder="Alex Rivera"
              className={inputClass}
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="reg-org" className="text-sm font-medium text-text-strong">
              Organization / Workspace name <span className="text-text-muted font-normal">(optional)</span>
            </label>
            <input
              id="reg-org"
              type="text"
              maxLength={80}
              value={organizationName}
              onChange={(e) => setOrganizationName(e.target.value)}
              placeholder="Acme Security Ops"
              className={inputClass}
            />
          </div>
          {error && (
            <p role="alert" className="bg-danger-soft border border-danger/30 text-danger rounded-lg p-3 text-sm font-medium m-0">
              {error}
            </p>
          )}
          <button
            type="submit"
            disabled={pending}
            className="w-full bg-primary text-white rounded-lg px-4 py-2.5 text-sm font-semibold hover:bg-primary-hover disabled:opacity-50 transition-colors mt-1"
          >
            {pending ? 'Creating account...' : 'Create account'}
          </button>
        </form>
      </section>
      <p className="text-sm text-text-muted mt-6 text-center mb-0">
        Already have an account?{' '}
        <a
          href="/login"
          onClick={(e) => { e.preventDefault(); onNavigateLogin(); }}
          className="text-primary font-medium hover:underline"
        >
          Sign in
        </a>
      </p>
    </>
  );
}
