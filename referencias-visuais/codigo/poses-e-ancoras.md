# Pose do jogador e âncoras de efeitos

Para corte sequencial, estude a pose que carrega energia e a pose que deixa a lâmina seguir. Para finalizador, separe mão livre, arma, peso e cabeça. As chaves de Nita orientam a distância temporal entre contenção e soltura. Punchy e Fluid & Foolish mostram por que a primeira pessoa precisa de enquadramento e por que a curva do item merece revisão própria. [Carga de Nita](../combate/nita-perto-01-inicio.png) · [Soltura de Nita](../combate/nita-perto-02-ativo.png) · [Inventário de clipes](../../audit/results/motion-clips.csv)

O laboratório usa PAL 1.1.6 para o jogador. O `.bbmodel` é a fonte editável e o JSON é consumido por `PlayerPoses`. Em `storm_combo`, um clipe contínuo cobre as batidas e o retorno. Em outros projetos, use os mesmos papéis e escolha os seus ticks. Sempre que houver pulso de contato, revise subquadros na preparação e recuperação. [Projeto Blockbench](../../lab-portable/art/player_poses.bbmodel) · [PlayerPoses.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/PlayerPoses.java) · [Geração dos clipes](../../lab-portable/tools/create-art.mjs)

```java
float offset = Math.max(0, currentGameTick - serverStartTick);
controller.triggerAnimation(clipId, offset);
```

O rastro de lâmina amostra dois pontos do modelo após `translateToHand`, transformação de empunhadura e `ItemDisplayContext`. Use o braço dominante e os UVs reais do item. Mantenha históricos distintos da mão local e do corpo externo, com tempo de vida curto e limpeza ao teletransportar ou cancelar. Cada par de amostras fornece os quatro vértices de uma seção da fita. [StormBladeLayer.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormBladeLayer.java) · [StormBladeTrail.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormBladeTrail.java)

Com a apresentação de modelo completo do PAL, a rotação residual do tronco pode deslocar o item durante um giro de mira. Para um clipe com arma que segue a visão, configure a camada do clipe no controlador. Assim, a correção entra na matriz da mão local e no rastro que a amostra. [PlayerPoses.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/PlayerPoses.java)

```java
controller.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
controller.setFirstPersonFollowsCamera(true);
```

No teste de retorno de mira, gire durante a espera de uma das batidas, volte ao alvo e capture a soltura. Compare em subquadros a borda da arma, o espaço da manga e a posição do efeito de mundo. Registre a diferença entre o yaw do tronco e a visão junto à imagem. [Cenário em TempestSmoke.java](../../lab-portable/src/smoke/java/dev/vfxlab-portable/client/TempestSmoke.java)

Para espelhar a mesma pose no lado canhoto, compartilhe a mão da execução entre a pose, a visibilidade do item e a malha lateral. `MirrorModifier.enabled` troca os ossos e os eixos do clipe. `FirstPersonConfiguration(true, true, !leftHanded, leftHanded)` mostra a arma no lado correspondente. No render de corte, multiplique o vetor lateral por `leftHanded ? -1 : 1` e use o mesmo vetor na pintura e na máscara de bloom. O servidor mantém o ponto de impacto como âncora comum. [Pista de rede](../../lab-portable/src/main/java/dev/vfxlab-portable/ComboCue.java) · [PlayerPoses.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/PlayerPoses.java) · [CopperMeshes.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/CopperMeshes.java)

Na primeira pessoa, preserve a mira, a identidade da arma e espaço para ver o contato. Na vista do corpo, use apoio, inclinação e seguimento do olhar. Um teste de perfil pode medir a trajetória da ponta. Um teste de enquadramento mede ocupação da manga e visibilidade da lâmina em subquadros. [Verificador de soltura](../../lab-portable/tools/verify-tempest-release.ps1) · [Inspeção de trilha e ponta](../../lab-portable/tools/review-tempest.mjs)

## Da ponta da arma à frente do efeito

Uma lâmina curva pede dois pontos de UV independentes. No Recife, a extremidade e a raiz cortante são dois texels da faixa metálica no PNG de 32×32. Converta a linha da imagem para o eixo Y do modelo. Amostre as duas posições depois da pose, da empunhadura e do `ItemDisplayContext`. Trabalhe com o histórico da passagem local ou externa. Guarde a amostra mais recente da ponta na batida de soltura. Uma frente cosmética pode partir desse ponto, percorrer uma curva e encontrar o VFX de mundo cuja posição veio do servidor. Depois da soltura, o pulso continua com sua própria duração, enquanto a arma recupera.

Para dar escala diferente aos rastros, pinte uma faixa curta de borda forte junto à lâmina e use um material de trajetória no mundo. No Recife, o U local segue as amostras antigas até a atual. O V=0 é o fio marfim e o V=1 se apaga para a raiz do metal. A faixa que viaja usa o mesmo gradiente de passagem no render e na máscara. Mantenha a janela local em poucos ticks, inclusive quando a frente de mundo tiver vida mais longa. [Ritmo e caudas de Nebu](../combate/nebu-perto-02-ativo.png) · [Prompts de combate](../../.agents/skills/minecraft-neoforge-vfx/references/prompts-combate-minecraft.md)

Em NeoForge, uma camada de item desenha o rastro no passe da mão do PAL e no passe externo. O laboratório da Foice no F: reúne os perfis no arquivo `src/main/java/dev/vfxlab-portable/client/HeldBladeTrail.java`. O teste grava a posição da ponta em `trilha.tsv` em quartos de tick e confirma que a passagem tomou a ponta como origem. Confira no framebuffer a antecipação, a chegada da frente e a recuperação. Teste a mão esquerda quando a habilidade tiver lado definido. Em runtime, preserve uma origem cosmética prevista pelo ator para situações em que o modelo está fora de alcance ou a amostra de pose envelheceu. [Roteiro de primeira entrega](primeira-entrega.md)

Na prova da Foice, a lâmina produziu 17 subquadros com trilha em cada câmera das duas mãos. A coordenada lateral da ponta ficou a até 0,018 bloco do espelho esperado em torno do jogador na arena. Na região da passagem lateral destra, o fio apareceu entre 26,25 e 27,00 ticks. O contraste da erupção varia com a semente e a orientação das placas. Meça a subida em instantes diferentes e cobre a área sustentada no pico. [Soltura perto](../laboratorio/recife-transferencia-perto.png) · [A distância](../laboratorio/recife-transferencia-distante.png) · [Mão esquerda](../laboratorio/recife-transferencia-canhota.png) · [Recuperação](../laboratorio/recife-transferencia-recuperacao.png)


## Medir apoio depois da pose

Em NeoForge 1.21.1 com PAL, uma `RenderLayer` de teste registrada em `EntityRenderersEvent.AddLayers` recebe o `PlayerModel` já animado. Feche o escopo no ator e na câmera controlada. Use o `PoseStack` pai que a camada recebeu, aplique `translateAndRotate` e leia o cubo da perna. No jogador vanilla desta arena, a sola está a 12/16 do pivô, com semilarguras de 2/16. Use os limites reais do cubo quando o modelo usar outra bota.

```java
poses.pushPose();
try {
    leg.translateAndRotate(poses);
    var matrix = poses.last().pose();
    var center = matrix.transformPosition(0, 12F / 16F, 0, new Vector3f());
    double lowest = Double.POSITIVE_INFINITY;
    var corner = new Vector3f();
    for (int x : new int[]{-1, 1}) {
        for (int z : new int[]{-1, 1}) {
            matrix.transformPosition(x * 2F / 16F, 12F / 16F, z * 2F / 16F, corner);
            lowest = Math.min(lowest, corner.y);
        }
    }
    return camera.add(center.x, lowest, center.z);
} finally {
    poses.popPose();
}
```

Guarde as duas solas no mesmo tick e parcial. Na janela em que um pé está plantado, calcule a altura relativa ao piso e a distância de cada amostra horizontal ao centro daquela janela. Registre quanto o outro pé se levantou, assim dois pés deslizando juntos ficam visíveis na prova. Na retomada da guarda, compare as duas solas com o início. A medição representa o modelo renderizado naquela câmera na arena de teste. Para armaduras e modelos de proporções diferentes, ajuste os cantos da sola.

No laboratório isolado do F:, a opção `-PreefStance` habilita a camada `ReefStanceLayer` e o replay de perfil usando o mesmo cliente das outras câmeras. `tools/verify-reef-stance.mjs` pega as janelas de apoio do roteiro da Foice e gera os números que acompanham a inspeção visual. Use os limites relativos ao tamanho do rig e à intenção da pose quando adaptar a receita. Camada de medição (original local experiment; files are not included) · Verificador de apoio (original local experiment; files are not included)

Na Foice do Recife, a profundidade máxima de interseção da sola caiu de 0,1985 para 0,0002 bloco no piso calibrado. A deriva durante o primeiro contato do corte caiu de 0,0852 para 0,0120 bloco e o pé livre ganhou até 0,0628 bloco de folga nessa janela. O teste continua medindo a erupção separadamente, onde a inclinação do corpo e o alcance visual da lâmina pedem mais movimento. Use o perfil junto das câmeras de ação. [Neutro](../laboratorio/recife-apoio-neutro.png) · [Preparo](../laboratorio/recife-apoio-preparo.png) · [Corte](../laboratorio/recife-apoio-corte.png) · [Erupção](../laboratorio/recife-apoio-erupcao.png) · [Passo](../laboratorio/recife-apoio-passo.png) · [Guarda](../laboratorio/recife-apoio-guarda.png)

