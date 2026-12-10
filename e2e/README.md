# Testes E2E do PESCD (issue #I)

Testes de interface com Playwright + JavaScript e PageObjects: 18 testes, um por user
story de REQUISITOS.md (V.01, U.01, AD.01, S.01–04, AL.01–04, PS.01–03, PR.01–04).

## Como executar

Pré-requisitos: JDK 17, Node 18+ e Docker.

```bash
docker compose up -d            # PostgreSQL e SeaweedFS (na raiz do repositório)
cd e2e
npm install
npx playwright install chromium
npm test                        # sobe a API (8082) e o front (5173), se ainda não estiverem no ar
```

Outros comandos: `npm run test:headed`, `npm run test:ui`, `npm run report`. Com a API e o front já
no ar (ou iniciados pelo CI): `E2E_SEM_SERVIDORES=1 npm test`. Outro endereço: `BASE_URL=...`.
Use um banco **descartável**: cada teste cria as próprias ofertas e alunos e não limpa ao final.

## Estrutura

```
e2e/
├── pages/      PageObjects (um por tela; sem asserções)
├── support/    constantes, dados únicos, PDF em memória, cliente da API e cenários
└── tests/      publico (V.01, U.01, AD.01), secretario, aluno e professor
```

## Convenções

- **Independência:** cada teste monta o próprio cenário pela API (`criarCenario`) e faz o login pela
  API (`autenticarComo`); o que é verificado passa pela interface. Só o U.01 usa a tela de login.
- **Sem `sleep`:** só espera automática e asserções web-first.
- **Títulos:** citam a story e a regra, como nos testes Java (`"PS.02 RN-4: ..."`).

## Bugs expostos (candidatos a #Q)

5 testes descrevem o que `REQUISITOS.md` exige e **hoje falham**. Estão com `test.fail(...)`: a suíte
fica verde enquanto o bug existe e **passa a falhar quando ele for corrigido** (aí, remova a linha).

| Teste | Bug |
|---|---|
| V.01 RN-1 | `formatDate` lê `"2099-02-01"` como UTC e exibe `31/01/2099` no fuso do Brasil. |
| AD.01 RN-1 | O formulário oferece o perfil "Aluno", que o back-end recusa. |
| AL.01 RN-1 | A lista de ofertas do aluno não mostra o professor responsável. |
| S.04 RN-1 | "Encerrar oferta" aparece em qualquer status da oferta. |
| PS.03 RN-3 | A frequência do aluno não vem pré-preenchida no formulário do supervisor. |
