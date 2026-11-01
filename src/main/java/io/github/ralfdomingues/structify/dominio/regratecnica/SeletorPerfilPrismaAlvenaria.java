package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;

/** Seleciona as dimensões e a carga experimental do prisma de referência por família de bloco. */
final class SeletorPerfilPrismaAlvenaria {
  Perfil selecionar(Material material) {
    return material == Material.BLOCO_CERAMICO
        ? new Perfil(new BigDecimal("0.19"), new BigDecimal("21.70"))
        : new Perfil(new BigDecimal("0.39"), new BigDecimal("67.30"));
  }

  record Perfil(BigDecimal comprimentoBloco, BigDecimal cargaPrisma) {}
}
