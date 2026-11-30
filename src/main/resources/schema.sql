-- Quita la obligatoriedad (NOT NULL) de la columna DNI de la tabla usuarios.
-- El registro ya no solicita el DNI, por lo que los usuarios nuevos se guardan con DNI nulo.
-- No se borra ni se modifica ningún DNI existente: los datos históricos se conservan.
--
-- Es idempotente y segura:
--  * IF EXISTS: en una BD vacía (tabla aún no creada por Hibernate) no hace nada.
--  * DROP NOT NULL sobre una columna que ya admite nulos no produce error.
-- Se ejecuta en cada arranque porque application.properties define spring.sql.init.mode=always.
-- La restricción UNIQUE de DNI se mantiene (PostgreSQL permite varios valores NULL).
ALTER TABLE IF EXISTS usuarios ALTER COLUMN dni DROP NOT NULL;
