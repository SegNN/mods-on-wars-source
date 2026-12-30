package com.flpv.tech;

public enum WeaponSpecialization {
   ASSAULT("Штурмовик", "Штурмовик", "Штурмовое вооружение и тактические винтовки"),
   MEDIC("Медик", "Медик", "Медицинское снаряжение и оружие самообороны"),
   MACHINE_GUNNER("Пулемётчик", "Пулемёт", "Тяжелые пулеметы и подавление огнем"),
   ARTILLERY("Артиллерист", "Артиллерия", "Минометы, расчетные орудия и тяжелые боеприпасы"),
   GRENADE_LAUNCHER("Гранатомётчик", "Гранатомёт", "Ручные гранатометы, подствольные выстрелы и фугасные боеприпасы"),
   ANTI_TANK("Анти-танк", "Анти-танк", "Тяжелые противотанковые комплексы, ПТРК и реактивные гранатометы"),
   COMMANDER("Командир", "Командир", "Командное снаряжение, связь и тактическое оружие"),
   RECON("Разведчик", "Разведчик", "Бесшумное оружие специального назначения и оптика"),
   SNIPER("Снайпер", "Снайпер", "Высокоточные снайперские винтовки и прицелы"),
   MECHANIC("Механик", "Механик", "Инженерные средства, баррикады и обвесы техники");

   private final String displayName;
   private final String shortName;
   private final String description;

   private WeaponSpecialization(String var3, String var4, String var5) {
      this.displayName = var3;
      this.shortName = var4;
      this.description = var5;
   }

   public String displayName() {
      return this.displayName;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public String getShortName() {
      return this.shortName;
   }

   public String description() {
      return this.description;
   }
}
