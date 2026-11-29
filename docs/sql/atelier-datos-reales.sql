-- =====================================================================
--  Atelier - DATOS REALES de la base local (volcado de PostgreSQL 18)
-- =====================================================================
--  Incluye las 20 prendas, 15 propuestas de diseno (con la prenda 155)
--  y los prompts usados por la IA. NO incluye flyway_schema_history:
--  Flyway la crea al arrancar el backend contra Supabase.
--
--  Uso: pegar todo en Supabase -> SQL Editor -> Run
--  Requisito: haber arrancado el backend una vez para que Flyway
--  cree el esquema V1..V5.
--
--  NOTA: las imagen_url son rutas /imagenes/... que apuntan a archivos
--  en disco. Hay que copiar backend/imagenes-diseno/ ademas de este SQL.
-- =====================================================================

--
-- PostgreSQL database dump
--


-- Dumped from database version 18.6
-- Dumped by pg_dump version 18.6

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Data for Name: prenda; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.prenda VALUES (64, 'Vestido de verano andino', 'vestido', 'casual', 'negro', 'viscosa', NULL, NULL, 'BORRADOR', '2026-10-13 13:30:11.515806-05', '2026-10-13 13:30:11.515806-05', 'vestido-de-verano-andino');
INSERT INTO public.prenda VALUES (65, 'Blusa lino natural', 'blusa', 'boho', 'crudo, terracota', 'lino', 'Blusa holgada de lino con bordados artesanales.', 'Fotografía de moda de una blusa estilo boho holgada confeccionada en lino natural color crudo, con delicados bordados artesanales en tono terracota en el escote y las mangas. Corte relajado y fluido, mangas tres cuartos abullonadas. Iluminación suave de estudio, fondo neutro, alta definición, detalles texturizados de la fibra de lino visibles.', 'GENERADA', '2026-10-14 00:14:11.237382-05', '2026-11-07 23:29:15.803425-05', 'blusa-lino-natural');
INSERT INTO public.prenda VALUES (28, 'Vestido de verano', 'vestido', 'casual', 'negro', 'viscosa', NULL, 'Vestido casual de viscosa negra, corte recto, manga larga, fotografiado sobre fondo de estudio neutro.', 'GENERADA', '2026-10-13 11:00:28.897297-05', '2026-10-13 11:01:52.346652-05', 'vestido-de-verano');
INSERT INTO public.prenda VALUES (122, 'vestido largo de lino color terracota, estilo boho, para verano', 'vestido', 'boho', 'terracota', '', 'vestido largo de lino color terracota, estilo boho, para verano', 'Fotografía de moda de un vestido largo fluido de lino color terracota, estilo boho, diseñado para verano. Corte largo con caída natural, tirantes anchos y sutiles detalles de pliegues fruncidos en el pecho. Tela de lino con textura orgánica y mate visible. Iluminación suave de atardecer, fondo neutro difuminado.', 'GENERADA', '2026-11-09 19:04:33.646486-05', '2026-11-09 19:04:43.546144-05', 'vestido-largo-de-lino-color-terracota-estilo-boho-para-verano');
INSERT INTO public.prenda VALUES (123, 'vestido largo de lino color terracota, estilo boho, para verano', 'vestido', 'boho', 'terracota', '', 'vestido largo de lino color terracota, estilo boho, para verano', 'Fotografía de moda de un vestido largo fluido de estilo boho para verano, confeccionado en lino de textura natural. Silueta relajada con corte en A, escote en V y mangas cortas abullonadas. Color terracota sólido. Iluminación suave de atardecer, fondo neutro minimalista, alta definición.', 'GENERADA', '2026-11-09 19:05:56.021224-05', '2026-11-09 19:06:04.703655-05', 'vestido-largo-de-lino-color-terracota-estilo-boho-para-verano-2');
INSERT INTO public.prenda VALUES (124, 'vestido largo de lino color terracota, estilo boho, para verano', 'vestido', 'boho', 'terracota', '', 'vestido largo de lino color terracota, estilo boho, para verano', 'Fotografía de moda de alta calidad de un vestido largo fluido de lino color terracota, estilo boho para verano. Corte acampanado con detalles de pliegues suaves, tirantes finos y silueta relajada. Textura natural de lino visible, iluminación suave de atardecer, fondo neutro minimalista, toma de cuerpo entero.', 'GENERADA', '2026-11-09 19:06:31.247921-05', '2026-11-09 19:06:49.569172-05', 'vestido-largo-de-lino-color-terracota-estilo-boho-para-verano-3');
INSERT INTO public.prenda VALUES (125, 'vestido con cuello redondo', 'vestido', 'minimalista', 'azul marino, blanco', '', 'vestido con cuello redondo', 'Fotografía de moda de alta calidad de un vestido minimalista de corte recto y longitud midi. La prenda tiene un diseño limpio con cuello redondo clásico. El patrón combina bloques de color en azul marino profundo y blanco óptido. Textura suave y fluida con acabado mate. Iluminación de estudio suave, sobre fondo neutro y sólido. Sin marcas ni logotipos.', 'GENERADA', '2026-11-09 19:13:50.404488-05', '2026-11-09 19:13:59.344121-05', 'vestido-con-cuello-redondo');
INSERT INTO public.prenda VALUES (126, 'Blusa de corte recto, cuello en V y mangas tres cuartos. Presenta cintura ligeramente entallada y un diseño elegante de ', 'vestido', 'minimalista', 'blanco, beige', '', 'Blusa de corte recto, cuello en V y mangas tres cuartos. Presenta cintura ligeramente entallada y un diseño elegante de estilo minimalista, ideal para ocasiones formales o casuales.', 'Fotografía de moda de una blusa elegante de corte recto, con cuello en V pronunciado y mangas tres cuartos. La silueta presenta una cintura ligeramente entallada. Paleta de colores en tonos blanco y beige. Textura de tela suave y mate, de estilo minimalista. Iluminación de estudio suave, fondo neutro, alta definición, enfoque nítido en los detalles de la prenda.', 'GENERADA', '2026-11-09 19:17:32.481206-05', '2026-11-09 19:17:41.445966-05', 'blusa-de-corte-recto-cuello-en-v-y-mangas-tres-cuartos-presenta-cintura-ligeramente-entallada-y-un-diseno-elegante-de');
INSERT INTO public.prenda VALUES (127, 'Blusa de corte recto, cuello en V y mangas tres cuartos. Presenta cintura ligeramente entallada y un diseño elegante de ', 'vestido', 'minimalista', 'blanco, beige', '', 'Blusa de corte recto, cuello en V y mangas tres cuartos. Presenta cintura ligeramente entallada y un diseño elegante de estilo minimalista, ideal para ocasiones formales o casuales.', 'Fotografía de moda de una blusa de corte recto y estilo minimalista en tonos blanco y beige. La prenda cuenta con cuello en V, mangas tres cuartos y una cintura ligeramente entallada. Textil de textura suave y caída fluida. Diseño limpio, elegante y sin estampados, marcas ni logos. Iluminación de estudio suave y fondo neutro.', 'GENERADA', '2026-11-09 19:17:41.605628-05', '2026-11-09 19:18:27.544407-05', 'blusa-de-corte-recto-cuello-en-v-y-mangas-tres-cuartos-presenta-cintura-ligeramente-entallada-y-un-diseno-elegante-de-2');
INSERT INTO public.prenda VALUES (129, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', NULL, 'BORRADOR', '2026-11-13 14:14:48.059642-05', '2026-11-13 14:14:48.059642-05', 'vestido-de-rayas-2');
INSERT INTO public.prenda VALUES (130, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', NULL, 'BORRADOR', '2026-11-13 14:14:48.939167-05', '2026-11-13 14:14:48.939167-05', 'vestido-de-rayas-3');
INSERT INTO public.prenda VALUES (131, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', NULL, 'BORRADOR', '2026-11-13 14:14:49.088253-05', '2026-11-13 14:14:49.088253-05', 'vestido-de-rayas-4');
INSERT INTO public.prenda VALUES (133, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', NULL, 'BORRADOR', '2026-11-13 14:14:49.507536-05', '2026-11-13 14:14:49.507536-05', 'vestido-de-rayas-6');
INSERT INTO public.prenda VALUES (128, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', 'Fotografía de moda de un vestido minimalista de corte midi, sin mangas y silueta recta. Patrón de rayas finas verticales en tono azul marino sobre fondo blanco. Confeccionado en tela de algodón con textura mate y ligera caída. Iluminación de estudio suave y neutra sobre fondo gris claro.', 'GENERADA', '2026-11-13 14:14:46.050133-05', '2026-11-13 14:14:56.867776-05', 'vestido-de-rayas');
INSERT INTO public.prenda VALUES (132, 'vestido de rayas', 'vestido', 'minimalista', 'azul marino', '', 'vestido de rayas', 'Fotografía de moda de alta calidad de un vestido midi minimalista con rayas verticales finas en color azul marino y fondo blanco. Silueta de corte recto y limpio, sin mangas, escote redondo y largo hasta la pantorrilla. La tela es un algodón estructurado de acabado mate. Iluminación de estudio suave sobre fondo neutro.', 'GENERADA', '2026-11-13 14:14:49.243197-05', '2026-11-13 14:15:43.24401-05', 'vestido-de-rayas-5');
INSERT INTO public.prenda VALUES (134, 'PRUEBA DIAGNOSTICO 503', 'vestido', 'boho', 'terracota', 'lino', 'vestido largo de lino terracota estilo boho para verano', 'Fotografía de moda de un vestido largo estilo boho para verano, confeccionado en lino color terracota. El corte es fluido y relajado, con silueta en A, mangas cortas abullonadas y detalles de pliegues suaves en el talle. Iluminación natural de exterior, fondo neutro y suave, alta calidad editorial, sin marcas ni logos.', 'GENERADA', '2026-11-13 14:16:23.394466-05', '2026-11-13 14:16:33.632514-05', 'prueba-diagnostico-503');
INSERT INTO public.prenda VALUES (136, 'vestido de rayas', 'vestido', 'elegante', 'azul marino', '', 'vestido de rayas', 'Fotografía de moda de alta costura de un vestido midi elegante con patrón de rayas en tono azul marino. Corte entallado en la cintura con falda de caída fluida, escote en V y mangas sutiles. Textura de tejido fino y sofisticado con sutil brillo mate. Iluminación de estudio suave, sobre fondo neutro minimalista.', 'GENERADA', '2026-11-13 14:23:09.747374-05', '2026-11-13 14:23:19.071737-05', 'vestido-de-rayas-7');
INSERT INTO public.prenda VALUES (135, 'blusa de lino color arena, estilo minimalista, para primavera', 'blusa', 'minimalista', 'arena', '', 'blusa de lino color arena, estilo minimalista, para primavera', 'Fotografía de moda de una blusa de lino color arena con diseño minimalista para primavera, corte fluido y limpio, manga larga, cuello redondo sutil, textura natural y visible del tejido de lino, sobre fondo neutro iluminado con luz natural suave, alta calidad fotográfica y realista.', 'GENERADA', '2026-11-13 14:17:53.310921-05', '2026-11-13 14:18:02.012463-05', 'blusa-de-lino-color-arena-estilo-minimalista-para-primavera');
INSERT INTO public.prenda VALUES (137, 'vestido', 'vestido', 'minimalista', 'azul marino', '', 'vestido', 'Fotografía de moda de alta calidad de un vestido minimalista largo en color azul marino, corte recto y limpio con silueta fluida, sin estampados ni logos, diseño elegante y depurado, iluminación de estudio suave, fondo neutro, enfoque nítido en los detalles de la prenda.', 'GENERADA', '2026-11-13 14:37:36.184699-05', '2026-11-13 14:37:44.621367-05', 'vestido');
INSERT INTO public.prenda VALUES (155, 'Vestido boho de lino', 'vestido', 'boho', 'terracota, beige', 'lino', 'Vestido fluido para primavera-verano', 'Vestido largo estilo boho de lino en color beige, tirantes finos, corte fluido con vuelo y detalles de bordados sutiles en el bajo, sobre un fondo neutro con iluminación de estudio, sin marcas ni logos.', 'GENERADA', '2026-11-17 16:57:16.837374-05', '2026-11-17 17:37:49.46922-05', 'vestido-boho-de-lino');


--
-- Data for Name: analisis_viabilidad; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.analisis_viabilidad VALUES (19, 28, false, 0, 'Vestido casual de viscosa negra, corte recto, manga larga, fotografiado sobre fondo de estudio neutro.', '2026-10-13 11:00:54.69146-05');
INSERT INTO public.analisis_viabilidad VALUES (40, 65, false, 0, 'La producción de esta blusa de lino natural no es viable actualmente porque no se cuenta con los materiales necesarios en el inventario. Falta por completo el lino natural, que es la materia prima principal para lograr la textura y frescura características de la prenda. Como alternativa, se sugiere utilizar algodón ligero para mantener una caída suave y transpirable similar. Esta opción sustituta permite iniciar la fabricación sin sacrificar la comodidad ni el estilo veraniego del diseño original.', '2026-11-07 21:47:40.901237-05');


--
-- Data for Name: material; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.material VALUES (79, 'Lino natural', 'tela', 'crudo', 'METRO', 120.500, 30.000, 'Textiles Lima', 18.75, true, '2026-10-14 00:14:10.289327-05');
INSERT INTO public.material VALUES (205, 'Lino natural', 'Tela', 'beige', 'METRO', 30.000, 5.000, 'Textiles Andinos', 12.50, true, '2026-11-17 16:57:54.175273-05');
INSERT INTO public.material VALUES (41, 'Viscosa', 'tela', 'negro', 'METRO', 4.000, 15.000, NULL, NULL, true, '2026-10-13 11:00:28.317494-05');


--
-- Data for Name: alternativa_stock; Type: TABLE DATA; Schema: public; Owner: -
--



--
-- Data for Name: prenda_material; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.prenda_material VALUES (19, 28, 41, 10.000);
INSERT INTO public.prenda_material VALUES (57, 155, 205, 3.500);


--
-- Data for Name: propuesta_diseno; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.propuesta_diseno VALUES (3, 65, '/imagenes/2026-11-07/808c9595-633a-492a-a249-1b1d33564d6d.jpg', 'Fotografía de moda de una blusa estilo boho holgada confeccionada en lino natural color crudo, con delicados bordados artesanales en tono terracota en el escote y las mangas. Corte relajado y fluido, mangas tres cuartos abullonadas. Iluminación suave de estudio, fondo neutro, alta definición, detalles texturizados de la fibra de lino visibles.', false, '2026-11-07 23:29:15.708693-05');
INSERT INTO public.propuesta_diseno VALUES (4, 122, '/imagenes/2026-11-09/bee96ad1-cced-4972-9107-2a72c13c10a2.jpg', 'Fotografía de moda de un vestido largo fluido de lino color terracota, estilo boho, diseñado para verano. Corte largo con caída natural, tirantes anchos y sutiles detalles de pliegues fruncidos en el pecho. Tela de lino con textura orgánica y mate visible. Iluminación suave de atardecer, fondo neutro difuminado.', false, '2026-11-09 19:04:43.537269-05');
INSERT INTO public.propuesta_diseno VALUES (5, 123, '/imagenes/2026-11-09/1bf6e0ae-9031-4dac-a81f-8083b19e5181.jpg', 'Fotografía de moda de un vestido largo fluido de estilo boho para verano, confeccionado en lino de textura natural. Silueta relajada con corte en A, escote en V y mangas cortas abullonadas. Color terracota sólido. Iluminación suave de atardecer, fondo neutro minimalista, alta definición.', false, '2026-11-09 19:06:04.703655-05');
INSERT INTO public.propuesta_diseno VALUES (6, 124, '/imagenes/2026-11-09/b9b90731-3827-45d3-8106-711e446d0038.jpg', 'Fotografía de moda de alta calidad de un vestido largo fluido de lino color terracota, estilo boho para verano. Corte acampanado con detalles de pliegues suaves, tirantes finos y silueta relajada. Textura natural de lino visible, iluminación suave de atardecer, fondo neutro minimalista, toma de cuerpo entero.', false, '2026-11-09 19:06:49.562752-05');
INSERT INTO public.propuesta_diseno VALUES (7, 125, '/imagenes/2026-11-09/8bd22c28-d142-497b-82ba-3d23a4807b0e.jpg', 'Fotografía de moda de alta calidad de un vestido minimalista de corte recto y longitud midi. La prenda tiene un diseño limpio con cuello redondo clásico. El patrón combina bloques de color en azul marino profundo y blanco óptido. Textura suave y fluida con acabado mate. Iluminación de estudio suave, sobre fondo neutro y sólido. Sin marcas ni logotipos.', false, '2026-11-09 19:13:59.329971-05');
INSERT INTO public.propuesta_diseno VALUES (8, 126, '/imagenes/2026-11-09/b685b0c5-2699-45ca-a90a-74ae2de407c7.jpg', 'Fotografía de moda de una blusa elegante de corte recto, con cuello en V pronunciado y mangas tres cuartos. La silueta presenta una cintura ligeramente entallada. Paleta de colores en tonos blanco y beige. Textura de tela suave y mate, de estilo minimalista. Iluminación de estudio suave, fondo neutro, alta definición, enfoque nítido en los detalles de la prenda.', false, '2026-11-09 19:17:41.440999-05');
INSERT INTO public.propuesta_diseno VALUES (9, 127, '/imagenes/2026-11-09/e3fb7b63-7a26-4a9b-9a47-a50307c67016.jpg', 'Fotografía de moda de una blusa de corte recto y estilo minimalista en tonos blanco y beige. La prenda cuenta con cuello en V, mangas tres cuartos y una cintura ligeramente entallada. Textil de textura suave y caída fluida. Diseño limpio, elegante y sin estampados, marcas ni logos. Iluminación de estudio suave y fondo neutro.', false, '2026-11-09 19:18:27.53769-05');
INSERT INTO public.propuesta_diseno VALUES (10, 128, '/imagenes/2026-11-13/ade9206d-e0b4-4454-a02c-3235dbd87c16.jpg', 'Fotografía de moda de un vestido minimalista de corte midi, sin mangas y silueta recta. Patrón de rayas finas verticales en tono azul marino sobre fondo blanco. Confeccionado en tela de algodón con textura mate y ligera caída. Iluminación de estudio suave y neutra sobre fondo gris claro.', false, '2026-11-13 14:14:56.849152-05');
INSERT INTO public.propuesta_diseno VALUES (11, 132, '/imagenes/2026-11-13/0fce1a02-9e0b-4da6-9078-1f1aecedbd5e.jpg', 'Fotografía de moda de alta calidad de un vestido midi minimalista con rayas verticales finas en color azul marino y fondo blanco. Silueta de corte recto y limpio, sin mangas, escote redondo y largo hasta la pantorrilla. La tela es un algodón estructurado de acabado mate. Iluminación de estudio suave sobre fondo neutro.', false, '2026-11-13 14:15:43.24401-05');
INSERT INTO public.propuesta_diseno VALUES (12, 134, '/imagenes/2026-11-13/df62977d-ec66-49eb-b34a-c3761a1af09e.jpg', 'Fotografía de moda de un vestido largo estilo boho para verano, confeccionado en lino color terracota. El corte es fluido y relajado, con silueta en A, mangas cortas abullonadas y detalles de pliegues suaves en el talle. Iluminación natural de exterior, fondo neutro y suave, alta calidad editorial, sin marcas ni logos.', false, '2026-11-13 14:16:33.623653-05');
INSERT INTO public.propuesta_diseno VALUES (13, 135, '/imagenes/2026-11-13/0cd2ca92-88ad-4acf-a7f4-a59002b09e93.jpg', 'Fotografía de moda de una blusa de lino color arena con diseño minimalista para primavera, corte fluido y limpio, manga larga, cuello redondo sutil, textura natural y visible del tejido de lino, sobre fondo neutro iluminado con luz natural suave, alta calidad fotográfica y realista.', false, '2026-11-13 14:18:02.004651-05');
INSERT INTO public.propuesta_diseno VALUES (14, 136, '/imagenes/2026-11-13/7a1d006b-8da4-47b2-aaf2-ff7a77d569b8.jpg', 'Fotografía de moda de alta costura de un vestido midi elegante con patrón de rayas en tono azul marino. Corte entallado en la cintura con falda de caída fluida, escote en V y mangas sutiles. Textura de tejido fino y sofisticado con sutil brillo mate. Iluminación de estudio suave, sobre fondo neutro minimalista.', false, '2026-11-13 14:23:19.064123-05');
INSERT INTO public.propuesta_diseno VALUES (15, 137, '/imagenes/2026-11-13/90f3e8d7-5ecc-4cd8-a1ec-53ac9bb58bb0.jpg', 'Fotografía de moda de alta calidad de un vestido minimalista largo en color azul marino, corte recto y limpio con silueta fluida, sin estampados ni logos, diseño elegante y depurado, iluminación de estudio suave, fondo neutro, enfoque nítido en los detalles de la prenda.', false, '2026-11-13 14:37:44.621367-05');
INSERT INTO public.propuesta_diseno VALUES (16, 155, '/imagenes/2026-11-17/e229e248-5c3e-4b75-a55d-4ec963776afb.jpg', 'Vestido boho largo de lino natural en color crudo para verano, corte fluido con mangas abullonadas y detalles de bordado sutil en el pecho, sobre fondo neutro con iluminación de estudio, sin personas ni marcas', false, '2026-11-17 17:37:15.573356-05');
INSERT INTO public.propuesta_diseno VALUES (17, 155, '/imagenes/2026-11-17/a2881334-a044-478f-98f3-6bf8d63efbfc.jpg', 'Vestido largo estilo boho de lino en color beige, tirantes finos, corte fluido con vuelo y detalles de bordados sutiles en el bajo, sobre un fondo neutro con iluminación de estudio, sin marcas ni logos.', false, '2026-11-17 17:37:49.467205-05');


--
-- Data for Name: tendencia; Type: TABLE DATA; Schema: public; Owner: -
--

INSERT INTO public.tendencia VALUES (25, 'Lino natural y bordados artesanales', 'AMERICA', 'PINTEREST', 'https://www.pinterest.com/pin/ejemplo', 'https://example.com/tendencia.jpg', 'crudo, terracota', 'boho', 'lino', '2026-10-14 00:14:12.393294-05');
INSERT INTO public.tendencia VALUES (42, 'Siluetas oversize en denim', 'EUROPA', 'PINTEREST', 'https://www.pinterest.com/pin/123456789/', 'https://example.com/tendencia.jpg', 'azul marino, crudo', 'oversize', 'denim', '2026-11-17 16:59:43.05845-05');


--
-- Name: alternativa_stock_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.alternativa_stock_id_seq', 24, true);


--
-- Name: analisis_viabilidad_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.analisis_viabilidad_id_seq', 78, true);


--
-- Name: material_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.material_id_seq', 271, true);


--
-- Name: prenda_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.prenda_id_seq', 199, true);


--
-- Name: prenda_material_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.prenda_material_id_seq', 63, true);


--
-- Name: propuesta_diseno_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.propuesta_diseno_id_seq', 17, true);


--
-- Name: tendencia_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.tendencia_id_seq', 46, true);


--
-- PostgreSQL database dump complete
--


