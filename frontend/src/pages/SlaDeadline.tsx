type Props = {
  dueAt: string | null;
  locale: string;
  timeZone: string;
};

export default function SlaDeadline({ dueAt, locale, timeZone }: Props) {
  if (dueAt === null) return <span>Deadline unknown</span>;

  const instant = new Date(dueAt);
  const formatOptions: Intl.DateTimeFormatOptions = {
    dateStyle: 'medium',
    timeStyle: 'long',
    timeZone
  };
  let formatter: Intl.DateTimeFormat;
  try {
    formatter = new Intl.DateTimeFormat(locale, formatOptions);
  } catch (error) {
    if (!(error instanceof RangeError)) throw error;
    formatter = new Intl.DateTimeFormat(undefined, formatOptions);
  }

  return (
    <span>
      UTC <time dateTime={dueAt}>{instant.toISOString()}</time>
      {' · Local '}<time dateTime={dueAt}>{formatter.format(instant)}</time>
    </span>
  );
}
