type Props = {
  dueAt: string | null;
  locale: string;
  timeZone: string;
};

export default function SlaDeadline({ dueAt, locale, timeZone }: Props) {
  if (dueAt === null) return <span>Deadline unknown</span>;

  const instant = new Date(dueAt);
  const local = new Intl.DateTimeFormat(locale, {
    dateStyle: 'medium',
    timeStyle: 'long',
    timeZone
  }).format(instant);

  return (
    <span>
      UTC <time dateTime={dueAt}>{instant.toISOString()}</time>
      {' · Local '}<time dateTime={dueAt}>{local}</time>
    </span>
  );
}
