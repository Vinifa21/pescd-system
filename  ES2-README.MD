# Contribuições de cada integrante
 ## Vinícius Ferreira
* #A
* #B
* #C
* #D
* #E
* #H Testes de unidade (início da tarefa e configuração do JaCoCo com a regra de 80% de branch coverage)
* #I Testes E2E: base do subprojeto `/e2e` (configuração, fixtures, cenários, BasePage) e testes V.01, U.01 e AD.01
* #K
* #M
* #Q(BUG-02 BugsServiceTest)
* #P Refatoração - Remoção de código duplicado (extração de classe):    
  Problema: StudentOfferController e StudentOfferApiController continham cópias idênticas do método pdfResponse,  
  que monta o cabeçalho e o tipo da resposta de download de PDF (code smell de código duplicado).
  Refatoração: extração para a classe PdfResponses (Extract Class / Move Method), usada pelos dois controllers.
  Motivação: uma mudança na resposta de download (como o tratamento do nome do arquivo no cabeçalho)   
  passa a ser feita em um só lugar, reduzindo o risco de os dois comportamentos divergirem.
  Garantias: o comportamento externo não muda e os testes de download existentes passam sem alteração, ademais
  a cobertura não diminui e a pipeline continua bem.

* #O (login.html)  Adição de IDs no forms, para garantir acessibilidade WCAG
 no SonarQube a descrição do warning era: "Add an 'id' attribute to this input field and associate it with a label"
## Pedro Leal
* #H Testes de unidade
* #I Testes E2E do professor supervisor (PS.01 a PS.03) e do aluno (AL.01 a AL.04), com os PageObjects dessas telas
* #G
* #N
* #O (remove imports nao utilizados)
* #P (remove checagem de status duplicada em SupervisorProfessorService)
* #Q (frequencia do aluno vem preenchida na aprov do relatorio, PS.03 RN-3)

## Ricardo Yukio
* #F Vídeo
* #H Testes de unidade
* #I Testes E2E do secretário (S.01 a S.04) e do professor responsável (PR.01 a PR.04), com os PageObjects dessas telas
* #L GitHub Actions
* #O ("Replace this usage of 'Stream.collect(Collectors.toList())' with 'Stream.toList()'")
* #P código duplicado em ProfessorResponsavelService
* #Q (BUG: S.04 RN-1) Botão "Encerrar oferta"

# Integrantes
* Vinícius Ferreira Araujo - 832915 - https://github.com/Vinifa21

* Pedro Leal Macedo - 832768 - https://github.com/plmacedo

* Ricardo Yukio Hoshino Doi - 834185 - https://github.com/ricardoyhd

# Observações:
Para ver o brach coverage:
cd ~/projetos/es2/pescd/pescd-system/target/site/jacoco
python3 -m http.server 8000
