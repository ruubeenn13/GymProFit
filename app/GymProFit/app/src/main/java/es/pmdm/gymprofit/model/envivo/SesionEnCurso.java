package es.pmdm.gymprofit.model.envivo;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

// ============================================================
// SesionEnCurso — la sesión en vivo mientras dura (GP-012), tal cual se escribe al
// fichero de la cuenta.
//
// Lleva todo lo que hace falta para seguir aunque Android cierre la app, se reinicie
// el móvil o la rutina se borre en el servidor: la rutina (id y nombres, copiados al
// empezar), el inicio del reloj, los ejercicios con su pauta y sus series TAL COMO SE
// ESCRIBIERON (texto: «57,» a medio teclear también), lo de la última vez de cada uno
// (GP-014), el cronómetro en marcha y el estado del guardado.
//
// Es un objeto de datos plano a propósito: Gson lo escribe y lo lee sin adaptadores,
// y la lógica vive en LogicaSesion, que se prueba sin Android. Los campos son públicos
// por lo mismo; quien los cambia es SesionEnCursoRepositorio, que escribe el fichero
// después de cada cambio.
//
// Es Serializable para Apuntar entreno (GP-241), que usa estos mismos ejercicios y series como
// borrador en su SavedStateHandle: así sus reglas (marcar, «Anterior», el récord y lo que se
// manda) son las de LogicaSesion y no una copia. Gson no mira serialVersionUID, que es estático.
// ============================================================
public class SesionEnCurso implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    /** Versión del formato del fichero. Sube si cambia la forma de lo guardado. */
    public static final int FORMATO = 1;

    /** Series como máximo por ejercicio: lo que admite la API. */
    public static final int MAX_SERIES = 20;

    /** Series vacías con las que entra un ejercicio añadido durante la sesión. */
    public static final int SERIES_AL_ANADIR = 3;

    /** Estado del guardado. Desde el primer intento, la sesión ya no se edita. */
    public enum Guardado {
        /** Entrenando: todo se puede cambiar. */
        EDITANDO,
        /** Hay un envío en el aire. Si el proceso muere así, al volver es un fallo. */
        GUARDANDO,
        /** No se pudo guardar (o no se sabe): sigue en el móvil, con reintentar. */
        FALLO
    }

    /** Estado de la carga de los ejercicios de la rutina. */
    public enum Carga { CARGANDO, LISTA, ERROR }

    public int formato = FORMATO;
    /** Dueño de la sesión: el fichero es por cuenta, y esto lo confirma al leerlo. */
    public int usuarioId;

    @Nullable public Integer rutinaId;
    @Nullable public String rutinaNombre;
    @Nullable public String programaNombre;
    /**
     * Idioma en que llegaron los nombres y las notas («es», «en»); null en una sesión de antes de
     * GP-251. Si la app pasa a otro con la sesión abierta, se vuelven a pedir (LogicaSesion.traducir).
     */
    @Nullable public String idioma;

    /** Cuándo se tocó «Empezar», en milisegundos de época. El reloj cuenta desde aquí. */
    public long inicioMs;

    public Carga carga = Carga.LISTA;
    public List<Ejercicio> ejercicios = new ArrayList<>();
    /** Para dar ids estables a las series nuevas. */
    public long siguienteId = 1;

    @Nullable public Cronometro cronometro;

    /** El descanso en marcha (GP-013), o null. Vive aquí para seguir si Android cierra la app. */
    @Nullable public Descanso descanso;

    // Lo de la hoja de terminar: se guarda con la sesión para que no se pierda.
    /** Minutos ajustados a mano; null = los del reloj. */
    @Nullable public Integer duracionAjustada;
    /** De 1 a 5, o null sin valorar. */
    @Nullable public Integer valoracion;
    @Nullable public String notas;

    public Guardado guardado = Guardado.EDITANDO;
    /** Nace en el primer intento de guardar y se reusa en cada reintento (GP-006). */
    @Nullable public String claveIdempotencia;
    /** Lo que se mandó en el primer intento: los reintentos mandan exactamente esto. */
    @Nullable public Integer duracionEnviada;
    /** Código del último fallo: HTTP, -1 red, 0 sin sesión en la respuesta. */
    public int codigoFallo;
    @Nullable public String mensajeFallo;

    /** Un ejercicio de la sesión: su pauta, lo hecho y lo de la última vez. */
    public static class Ejercicio implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public long id;
        public int ejercicioId;
        @Nullable public String nombre;

        // Pauta de la rutina, como en el detalle. Nulos en un ejercicio añadido aquí.
        public int seriesPauta;
        public int repeticionesPauta;
        @Nullable public Integer minimo;
        @Nullable public Integer maximo;
        /** La de la pauta de la rutina: REPETICIONES, SEGUNDOS o null. */
        @Nullable public String medida;
        /**
         * La del ejercicio en el catálogo (GP-130): REPETICIONES, SEGUNDOS o null si no se
         * sabe (una sesión guardada antes, o una API de antes). Vale si la pauta no dice nada.
         */
        @Nullable public String medidaEjercicio;
        /** PIERNA, BRAZO, LADO o null. */
        @Nullable public String porLado;
        @Nullable public Integer descanso;
        @Nullable public String notasPauta;
        /** Si viene de la rutina (con pauta) o se añadió durante la sesión. */
        public boolean deRutina;

        public List<Serie> series = new ArrayList<>();

        /** Si ya se preguntó a /sesiones/ultima-vez por él. Sin preguntar, no se sabe. */
        public boolean anteriorCargado;
        /** Día de la última vez, «yyyy-MM-ddTHH:mm:ss»; null si no la hubo. */
        @Nullable public String anteriorFecha;
        public List<SerieAnterior> anterior = new ArrayList<>();

        /** Si ya se supo cuál es su mejor marca (GP-210). Sin saberlo no se celebra nada. */
        public boolean marcaCargada;
        /** Su mejor marca de siempre antes de esta sesión; null si nunca la hubo. */
        @Nullable public Marca marca;
        /**
         * La serie que batió la marca y se celebró. Una sola por ejercicio y sesión
         * (DEC-039, decisión 4 de la firma visual): que esté puesta ya es haberla celebrado.
         * No dice qué fila es el récord ahora: eso sale de los valores de las series
         * ({@code LogicaRecordVivo.serieRecord}, GP-293).
         */
        @Nullable public Long recordSerieId;
    }

    /**
     * Una marca de un ejercicio, con la misma regla que la API (GP-088): kilos con sus
     * repeticiones, solo repeticiones o segundos. El peso va como texto con punto
     * decimal («82.5») para comparar sin errores de coma flotante.
     */
    public static class Marca implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        /** PESO, REPETICIONES o TIEMPO, como {@code Record.TIPO_*}. */
        public String tipo;
        @Nullable public String peso;
        public int repeticiones;
        public int segundos;

        public Marca() { }

        public Marca(String tipo, @Nullable String peso, int repeticiones, int segundos) {
            this.tipo = tipo;
            this.peso = peso;
            this.repeticiones = repeticiones;
            this.segundos = segundos;
        }
    }

    /** Una serie tal como se va escribiendo. */
    public static class Serie implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public long id;
        public String peso = "";
        public String repeticiones = "";
        /** En las series por tiempo: «40» o «0:40». */
        public String segundos = "";
        public boolean hecha;
    }

    /** Una serie de la última vez, como la da la API. */
    public static class SerieAnterior implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public int numero;
        /** Kilos como texto exacto de la API («57.50»); null en peso corporal. */
        @Nullable public String peso;
        public int repeticiones;
        @Nullable public Integer segundos;

        public SerieAnterior() { }

        public SerieAnterior(int numero, @Nullable String peso, int repeticiones, @Nullable Integer segundos) {
            this.numero = numero;
            this.peso = peso;
            this.repeticiones = repeticiones;
            this.segundos = segundos;
        }
    }

    /** El cronómetro de una serie por tiempo, en marcha. Cuenta desde {@link #inicioMs}. */
    public static class Cronometro implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public long serieId;
        public long inicioMs;
        public boolean avisoMinimo;
        public boolean avisoMaximo;
    }

    /**
     * El descanso entre series, en marcha (GP-013). Termina en {@link #finMs}; la cuenta
     * atrás se pinta desde ahí, así que no se para aunque Android cierre la app.
     */
    public static class Descanso implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        /** La serie cuyo marcado lo empezó: desmarcarla lo quita. */
        public long serieId;
        /** Cuándo acaba, en milisegundos de época. */
        public long finMs;
        /** Lo que dura en total, con los ±15 s: para la barra de progreso. */
        public long duracionMs;
    }
}
