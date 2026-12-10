// Arquivos gerados em memória para os uploads (nada de fixtures no disco).
// O formato é o aceito por locator.setInputFiles().

export function pdf(nome = 'documento.pdf') {
  return {
    name: nome,
    mimeType: 'application/pdf',
    buffer: Buffer.from('%PDF-1.4\n% Arquivo de teste E2E (PESCD)\n%%EOF\n'),
  };
}

// CSV no formato do S.02 RN-3: cabeçalho RA,NOME_COMPLETO,EMAIL.
export function csvDeAlunos(alunos, nome = 'alunos.csv') {
  const linhas = ['RA,NOME_COMPLETO,EMAIL', ...alunos.map((a) => `${a.ra},${a.nome},${a.email}`)];
  return {
    name: nome,
    mimeType: 'text/csv',
    buffer: Buffer.from(linhas.join('\n'), 'utf-8'),
  };
}
