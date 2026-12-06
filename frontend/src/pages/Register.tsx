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
    'bg-bg-canvas border border-border-default rounded-lg px-3 py-2 w-full text-sm text-text-strong';

  return (
    <section className="panel" aria-labelledby="register-title">
      <p className="eyebrow">GET STARTED</p>
      <h1 id="register-title" className="text-lg font-semibold text-text-strong mb-1">
        Create your PatchIt workspace
      </h1>
      <p className="text-sm text-text-muted mb-5">
        Automatically provisions your tenant and default remediation team.
      </p>
      <form onSubmit={(e) => { void submit(e); }} className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <label htmlFor="reg-email" className="text-xs font-medium text-text-strong">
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
          <label htmlFor="reg-password" className="text-xs font-medium text-text-strong">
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
          <label htmlFor="reg-name" className="text-xs font-medium text-text-strong">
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
          <label htmlFor="reg-org" className="text-xs font-medium text-text-strong">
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
          <p role="alert" className="notice-error text-sm m-0">
            {error}
          </p>
        )}
        <button
          type="submit"
          disabled={pending}
          className="w-full py-2.5 px-4 rounded-lg text-sm font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50 transition-colors"
        >
          {pending ? 'Creating workspace…' : 'Create account'}
        </button>
      </form>
      <p className="text-xs text-text-muted text-center mt-5 mb-0">
        Already have an account?{' '}
        <a
          href="/login"
          onClick={(e) => { e.preventDefault(); onNavigateLogin(); }}
          className="text-primary font-medium hover:underline"
        >
          Sign in
        </a>
      </p>
    </section>
  );
}
