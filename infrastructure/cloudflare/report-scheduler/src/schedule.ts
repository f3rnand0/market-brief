const BERLIN_TIME_ZONE = "Europe/Berlin";
const DISPATCH_HOUR = 8;
const DISPATCH_MINUTE = 50;

const berlinClock = new Intl.DateTimeFormat("en-GB", {
  timeZone: BERLIN_TIME_ZONE,
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
});

export function isBerlinDispatchTime(scheduledTimeMs: number): boolean {
  const parts = berlinClock.formatToParts(new Date(scheduledTimeMs));
  const hour = Number(parts.find((part) => part.type === "hour")?.value);
  const minute = Number(parts.find((part) => part.type === "minute")?.value);
  return hour === DISPATCH_HOUR && minute === DISPATCH_MINUTE;
}
