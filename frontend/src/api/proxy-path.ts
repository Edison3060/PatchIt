export function proxyTargetPath(path: string): string {
  return path.replace(/^\/api\/actuator\/health(?=$|\?)/, '/actuator/health');
}
