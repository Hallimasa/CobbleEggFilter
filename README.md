# Create: Cobble Egg Filter

Addon para **Create 6.0.10** + **Cobblemon 1.8.4** + **Cobbreeding 2.4.1** (NeoForge 21.1.265, MC 1.21.1): as mesmas
versões do modpack *TESTE - Savage Punch (RAM)*.

Adiciona o **Filtro de Ovos Pokémon** (`cobbleeggfilter:egg_filter`), um novo tipo de filtro do Create, ao lado do
Filtro de Lista, do Filtro de Atributos e do Filtro de Pacotes. Ele funciona em qualquer lugar que aceite filtro:
funis, esteiras, braços mecânicos, depósitos inteligentes, Stock Keeper...

## Critérios

| Critério | De onde vem | Funciona no cliente? |
|---|---|---|
| Natureza | propriedades do Pokémon | só no servidor* |
| Shiny | propriedades | só no servidor* |
| Habilidade oculta | propriedades + dados da espécie | só no servidor* |
| IV 31 em atributos escolhidos (PS, Ataque, Defesa, Atq. Esp., Def. Esp., Velocidade) | propriedades | só no servidor* |
| Tem movimento de ovo | propriedades | só no servidor* |

Modos (mesmos ícones do Filtro de Atributos): **permitir se qualquer critério bater**, **permitir se todos baterem**
(padrão) e **bloquear quem bater**. Sem nenhum critério, o filtro aceita qualquer ovo Pokémon.

\* O modpack usa `eggEncryptionEnabled: true`, então essas informações só existem criptografadas no item (veja
abaixo). Os testes de filtro do Create rodam no servidor, onde a chave existe, então a triagem por esteira/funil
funciona normalmente. As telas que testam no cliente (ex.: categorias do Stock Keeper) não enxergam nenhum desses
critérios quando a criptografia está ligada.

Se a chave do servidor mudar (arquivo `config/cobbreeding/encryption` apagado ou trocado), os ovos antigos não
descriptografam mais: o AES devolve lixo sem dar erro. O mod confere a espécie descriptografada com
`cobbreeding:name` e, se não bater, trata o ovo como ilegível (nenhum critério bate) e avisa uma vez no log.

Crafting: `pepita de latão + ovo + pepita de latão` (em linha). Como os filtros do Create, o filtro sai da receita
sem configuração e só ganha uma quando o jogador abre a tela dele; até lá age como um filtro de item comum. Colocar
o filtro sozinho na mesa limpa a config; filtro configurado + filtro limpo copia a config (receita de cópia do
Create). Com o JEI instalado, a aba de informações do item explica como usar.

Comando de depuração (precisa de OP): `/eggfilter inspect` com um ovo na mão principal mostra tudo o que foi
extraído; com um Filtro de Ovos na outra mão, diz se o ovo passa.

## O que os ovos do Cobbreeding guardam

Levantado a partir do bytecode do `Cobbreeding-neoforge-2.4.1.jar` (não havia ovos salvos nos mundos locais):

| Componente | Tipo | Conteúdo |
|---|---|---|
| id do item | – | `cobbreeding:<tipo1>[_<tipo2>]_pokemon_egg`, `cobbreeding:manaphy_egg` ou `cobbreeding:pokemon_egg` (aleatório) |
| `cobbreeding:name` | String | `"eevee"` ou `"espécie Forma"` |
| `cobbreeding:timer` / `cobbreeding:second` | int | tempo de choco restante |
| `cobbreeding:version` | String | `"2.0.3"` |
| `cobbreeding:pokemon_properties` | String | PokemonProperties em texto puro (criptografia desligada) |
| `cobbreeding:egg_info` | String | as mesmas PokemonProperties em AES/CBC/NoPadding + Base64 (criptografia ligada) |

A chave AES fica em `config/cobbreeding/encryption` no **servidor**. Se o cliente tentar descriptografar, o
Cobbreeding gera uma chave nova e errada; por isso este mod só descriptografa no lado do servidor.

As propriedades do ovo contêm: `species`, `form`, `ivs`, `nature`, `moves` (egg moves), `ability`, `pokeball`,
`shiny`, `alpha` e as *features* herdadas. Gênero e nível não são definidos no ovo (são sorteados ao chocar).

## Compilar e testar

Crie um `local.properties` na raiz apontando para a pasta `mods` de uma instância com Create, Cobblemon,
Cobbreeding e JEI (o arquivo não vai para o git):

```properties
modpack_mods_dir=/caminho/para/a/instancia/minecraft/mods
```

```bash
./gradlew build                 # gera build/libs/cobbleeggfilter-<versão>.jar e copia para a pasta mods (installToPack)
./gradlew runGameTestServer     # servidor de teste com os mods reais do pack; roda os testes automáticos
./gradlew runClient             # cliente de desenvolvimento com Create/Cobblemon/Cobbreeding
```

As dependências são lidas direto dessa pasta `mods` (os nomes dos jars ficam no `gradle.properties`). O Gradle copia
esses jars para `run/mods` antes das execuções de desenvolvimento. Depois de cada `build`, a tarefa `installToPack`
copia o jar do mod para a mesma pasta `mods`, trocando versões antigas dele.

## Licença

Código sob a licença MIT (veja `LICENSE`). A logo é arte própria deste projeto. Nenhum asset do Create, do Cobblemon
ou do Cobbreeding é distribuído aqui: o ícone do filtro é um modelo que empilha, em tempo de execução, a textura do
Filtro de Atributos do Create e a do ovo normal do Cobbreeding, lidas dos jars desses mods.

A tela do filtro desenha pedaços da textura do Filtro de Atributos do Create em tempo de execução (a textura é lida
do jar do Create instalado; nada é copiado, já que os assets do Create são "All Rights Reserved").
