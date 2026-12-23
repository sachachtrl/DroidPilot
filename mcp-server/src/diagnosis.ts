import * as z from 'zod/v4';
import { ReportError, type Report } from './report.ts';

const MAX_VALUE_LENGTH = 300;

const line = z.string().trim().min(1).max(1000);
const source = z
  .string()
  .max(400)
  .describe('Path of the value in the report, such as battery/temperatureCelsius or apps/<packageName>/targetSdk');

export const diagnosisSchema = z.strictObject({
  problem: line.describe("The user's problem, in their words"),
  summary: line,
  observations: z
    .array(z.strictObject({ statement: line, source }))
    .min(1)
    .max(30)
    .describe('Facts only. The server adds the real value of each source'),
  anomalies: z
    .array(z.strictObject({ statement: line, sources: z.array(source).min(1).max(10) }))
    .max(20)
    .describe('What looks unusual. Empty if nothing does'),
  explanation: z.string().trim().min(1).max(5000).describe('Technical explanation. Present hypotheses as such'),
  confidence: z.strictObject({ level: z.enum(['low', 'medium', 'high']), reason: line }),
  nextSteps: z.array(line).min(1).max(15).describe('Actions for the user. DroidPilot changes nothing itself'),
  missingInformation: z.array(line).max(20).describe('What would have helped but is not in the report'),
});

export type Diagnosis = z.infer<typeof diagnosisSchema>;

/** Writes the diagnosis next to the values it relies on. Fails if a source does not exist. */
export function renderDiagnosis(report: Report, diagnosis: Diagnosis): string {
  const evidence = (path: string) => `\`${path}\` = \`${shortValue(resolve(report, path))}\``;
  const list = (items: string[]) => (items.length === 0 ? 'None.' : items.map((item) => `- ${item}`).join('\n'));
  const absent = Object.entries(report.sections).flatMap(([name, section]) =>
    'data' in section ? [] : [`Section \`${name}\`: ${section.unavailable}`],
  );

  return [
    '# Diagnostic report',
    `Problem: ${diagnosis.problem}\n\nBased on the DroidPilot report exported at ${report.exportedAt}.`,
    `## Summary\n\n${diagnosis.summary}`,
    `## Observed information\n\n${list(
      diagnosis.observations.map((item) => `${item.statement} (${evidence(item.source)})`),
    )}`,
    `## Potential anomalies\n\n${list(
      diagnosis.anomalies.map((item) => `${item.statement} (${item.sources.map(evidence).join(', ')})`),
    )}`,
    `## Technical explanation\n\n${diagnosis.explanation}`,
    `## Confidence level\n\n${diagnosis.confidence.level}: ${diagnosis.confidence.reason}`,
    `## Recommended next steps\n\n${list(diagnosis.nextSteps)}`,
    `## Information that could not be collected\n\n${list([...absent, ...diagnosis.missingInformation])}`,
  ].join('\n\n');
}

/** Follows section/field/... Items of a list are found by package name, by name, or by position. */
function resolve(report: Report, path: string): unknown {
  const [name = '', ...fields] = path.split('/');
  const fail = (problem: string): never => {
    throw new ReportError(`Invalid source "${path}": ${problem}`);
  };
  const section = Object.entries(report.sections).find(([key]) => key === name)?.[1];
  if (section === undefined) {
    return fail(`no section "${name}". Sections: ${Object.keys(report.sections).join(', ')}.`);
  }
  if (!('data' in section)) return fail(`the section is unavailable (${section.unavailable}).`);

  let value: unknown = section.data;
  for (const field of fields) {
    if (Array.isArray(value)) {
      value =
        value.find((item) => item?.packageName === field || item?.name === field) ??
        (/^\d+$/.test(field) ? value[Number(field)] : undefined);
      if (value === undefined) return fail(`no item "${field}".`);
    } else if (typeof value === 'object' && value !== null && Object.hasOwn(value, field)) {
      value = (value as Record<string, unknown>)[field];
    } else {
      const known = typeof value === 'object' && value !== null ? Object.keys(value).join(', ') : 'none';
      return fail(`no field "${field}". Fields: ${known}.`);
    }
  }
  if (typeof value === 'object' && value !== null && 'unavailable' in value) {
    return fail(`the value is unknown (${String(value.unavailable)}). List it in missingInformation instead.`);
  }
  return value;
}

function shortValue(value: unknown): string {
  // A backtick would end the code span around the value.
  const text = JSON.stringify(value).replaceAll('`', "'");
  return text.length > MAX_VALUE_LENGTH ? `${text.slice(0, MAX_VALUE_LENGTH)}…` : text;
}
