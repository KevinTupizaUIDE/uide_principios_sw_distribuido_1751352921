package server;

import java.util.Collections;
import java.util.List;
import java.util.Arrays;

/**
 * Catalogo: conjunto de personajes del juego (10 personajes x 4 pistas).
 * Las pistas son descripciones propias (no son citas textuales de las peliculas).
 */
public final class Catalogo {

    public static final List<Personaje> PERSONAJES = Collections.unmodifiableList(Arrays.asList(
        new Personaje("vader", "Darth Vader", "Star Wars",
            new String[]{"darth vader", "vader", "anakin skywalker", "anakin"},
            new String[]{
                "Mi respiración se escucha a través de una máscara negra.",
                "Mi sable de luz es de color rojo.",
                "Antes de pasarme al lado oscuro era un Jedi llamado Anakin.",
                "Soy el padre de Luke y de Leia."}),
        new Personaje("yoda", "Yoda", "Star Wars",
            new String[]{"yoda", "maestro yoda"},
            new String[]{
                "Soy pequeño, verde y tengo orejas largas.",
                "Cuando hablo, coloco las palabras en un orden muy particular.",
                "Pasé mi exilio en el pantano del planeta Dagobah.",
                "Fui maestro Jedi durante cientos de años."}),
        new Personaje("sparrow", "Jack Sparrow", "Piratas del Caribe",
            new String[]{"jack sparrow", "capitan jack sparrow", "jack", "sparrow"},
            new String[]{
                "Soy un pirata que camina con un balanceo muy peculiar.",
                "Mi brújula no señala el norte sino lo que más deseo.",
                "Mi barco se llama Perla Negra.",
                "Me encanta el ron y siempre intento escapar con astucia."}),
        new Personaje("gandalf", "Gandalf", "El Señor de los Anillos",
            new String[]{"gandalf", "gandalf el gris", "gandalf el blanco"},
            new String[]{
                "Soy un mago de barba larga que viaja con un baston.",
                "Acompañé a Frodo y a la Comunidad del Anillo.",
                "Caí en las minas de Moria enfrentando a un Balrog.",
                "Regresé de la muerte vestido de blanco."}),
        new Personaje("simba", "Simba", "El Rey León",
            new String[]{"simba"},
            new String[]{
                "Soy un cachorro de león que creció entre las tierras del reino.",
                "Mi padre se llamaba Mufasa y mi tío, Scar.",
                "Aprendí a vivir sin preocupaciones junto a Timon y Pumba.",
                "Volví a Pride Rock para ocupar el lugar que me correspondia."}),
        new Personaje("woody", "Woody", "Toy Story",
            new String[]{"woody", "sheriff woody", "el sheriff woody"},
            new String[]{
                "Soy un juguete con forma de vaquero.",
                "Mi dueño se llama Andy.",
                "Tengo una cuerda en la espalda para que hable.",
                "Mi mejor amigo es el guardián espacial Buzz Lightyear."}),
        new Personaje("shrek", "Shrek", "Shrek",
            new String[]{"shrek"},
            new String[]{
                "Soy un ogro de color verde que vive en un pantano.",
                "Mi compañero de aventuras es un burro que habla sin parar.",
                "Rescaté a una princesa que se transforma al caer la noche.",
                "Me casé con Fiona."}),
        new Personaje("hermione", "Hermione Granger", "Harry Potter",
            new String[]{"hermione granger", "hermione", "hermione jean granger"},
            new String[]{
                "Estudié en el colegio Hogwarts, en la casa Gryffindor.",
                "Mis mejores amigos son Harry y Ron.",
                "Soy hija de muggles y una de las mejores estudiantes de mi generación.",
                "Usé un giratiempo para asistir a más clases de las que cabían en el horario."}),
        new Personaje("neo", "Neo", "The Matrix",
            new String[]{"neo", "thomas anderson", "thomas a anderson"},
            new String[]{
                "Trabajaba como programador con otro nombre: Thomas Anderson.",
                "Elegí la pastilla roja en lugar de la azul.",
                "Muchos me consideran el elegido.",
                "Puedo esquivar balas dentro de la Matrix."}),
        new Personaje("indiana", "Indiana Jones", "Indiana Jones",
            new String[]{"indiana jones", "indy", "henry jones", "indiana"},
            new String[]{
                "Soy profesor de arqueología y aventurero.",
                "Siempre llevo sombrero y un látigo.",
                "Las serpientes me dan mucho miedo.",
                "Una vez busqué el Arca de la Alianza antes que los nazis."})
    ));

    private Catalogo() {
    }
}
