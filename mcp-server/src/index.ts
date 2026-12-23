#!/usr/bin/env node
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { StdioServerTransport } from '@modelcontextprotocol/server/stdio';
import { createServer } from './server.ts';

const [path, ...extra] = process.argv.slice(2);
if (path === undefined || path.startsWith('-') || extra.length > 0) {
  // stdout is reserved for the protocol.
  console.error('Usage: droidpilot-mcp <report file, or directory that contains the reports>');
  process.exit(2);
}

const { version } = JSON.parse(readFileSync(new URL('../package.json', import.meta.url), 'utf8')) as {
  version: string;
};
await createServer(resolve(path), version).connect(new StdioServerTransport());
