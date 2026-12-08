# Coisas para aplicar

Em ordem de prioridade. Marque com `[x]` quando concluir.

## Correção e robustez

- [x] **Proteção contra chave AES errada.** Se `config/cobbreeding/encryption` for apagado ou trocado, o AES/CBC sem
  padding não dá erro: devolve lixo, e hoje o mod trata esse lixo como "não shiny" (um filtro "Shiny: Não" deixaria
  passar). Descartar a leitura quando a espécie descriptografada não bater com `cobbreeding:name` e tratar como
  "desconhecido". Incluir um GameTest com ovo criptografado por outra chave.
- [x] **A tela não mostra as opções escolhidas** (visto no jogo: os campos ficam vazios, só o tooltip mostra o
  valor). Causa: o `Label` do Create desenha `text.plainCopy()`, que descarta os "filhos" do texto, e os rótulos
  são montados como `Component.empty().append(nome).append(": ").append(valor)`, com tudo nos filhos. Corrigir
  montando o rótulo com o texto na raiz (ex.: um `Component.translatable` com argumentos ou um literal já
  resolvido) e conferir no jogo.
- [x] **Remover os critérios de espécie (nome) e de tipo do filtro.** Tirar da config, da tela, do tooltip, das
  traduções e dos testes. Com 5 critérios (natureza, shiny, hab. oculta, IVs, mov. de ovo) a tela pode ficar mais
  baixa. O `EggReader` continua lendo espécie e tipo (usados pelo `/eggfilter inspect` e pela proteção acima).
- [x] **Limpar o cache de ovos ao parar o servidor** (`ServerStoppedEvent`). Em singleplayer, trocar de mundo hoje
  mantém as leituras em memória.
- [x] **Filtro sem configuração igual aos filtros do Create:** a receita entrega o filtro sem config, e ele só ganha
  config quando o jogador abre a tela. Sem `inventoryTick`, cópia com as regras padrão do Create e sem tooltip
  enquanto não tiver config.

## Verificação

- [x] **Ver a tela no jogo:** rótulos aparecendo, textos cabendo nos campos e escala de GUI 4 em 1080p (conferido
  nos prints de 2026-12-08, em inglês).
- [ ] **Stock Keeper** (o usuário usa e gostou da ideia; vai testar): confirmar que as categorias com Filtro de Ovos
  funcionam. Elas testam o filtro no cliente: com ovos criptografados o cliente não lê nenhum dos critérios; sem
  criptografia (caso do servidor), lê tudo.
- [x] **Config de criptografia do servidor:** `eggEncryptionEnabled: false` lá; o pack continua com `true` (decisão
  do usuário). O mod precisa funcionar nos dois cenários.

## Integração

- [x] Descrição do item no JEI (falta conferir no jogo).

## Projeto

- [x] Revisar a receita (pepita de latão + ovo + pepita de latão, aprovada).
- [x] Tarefa Gradle `installToPack` para copiar o jar para a pasta `mods` do modpack depois de cada build.
- [x] `git init`, primeiro commit e repositório público: https://github.com/Hallimasa/CobbleEggFilter
- [x] Logo do mod (`logoFile` no `neoforge.mods.toml`): simples, com uma chave inglesa e ovos, em arte própria.

## Por último

- [x] **Escolher quais IVs precisam estar em 31:** 6 botões (PS, Atq, Def, AtE, DfE, Vel) ao lado do campo "IVs
  31"; o ovo precisa ter 31 em todos os marcados. Falta conferir a tela no jogo.
- [ ] **Juntar os dois critérios de IV** (pedido do usuário, 2026-12-08). "IVs 31: N ou mais" ficou redundante ao lado
  dos botões de atributo, e os botões ficaram apertados (no jogo, "SpA" e "SpD" encostam na borda). Proposta, aguardando
  a decisão do usuário:
  - **A (recomendada): manter a contagem, compacta.** A linha 3 vira uma faixa inteira: um seletor pequeno "≥N" (rolar
    para mudar, 0 = desligado) e os 6 botões com o dobro da largura atual. A contagem continua servindo para "5 IVs
    quaisquer", que é o caso comum de breeding; os botões servem para "esses atributos específicos".
  - **B: remover a contagem.** A linha 3 fica só com os 6 botões, bem largos. Perde-se o "N IVs quaisquer em 31".
  Filtros já configurados com contagem: em A nada muda; em B a contagem é ignorada.

