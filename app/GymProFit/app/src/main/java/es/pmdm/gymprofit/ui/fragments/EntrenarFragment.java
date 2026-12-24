package es.pmdm.gymprofit.ui.fragments;

import es.pmdm.gymprofit.envivo.SesionEnCursoRepositorio;
import es.pmdm.gymprofit.model.envivo.SesionEnCurso;
import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.model.ejercicio.Ejercicio;
import es.pmdm.gymprofit.model.programa.Programa;
import es.pmdm.gymprofit.model.programa.ProgramaQueSigue;
import es.pmdm.gymprofit.model.rutina.Rutina;
import es.pmdm.gymprofit.model.sesion.SesionEntrenamiento;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.CatalogoEjercicios;
import es.pmdm.gymprofit.network.ProgramaApi;
import es.pmdm.gymprofit.network.RutinaApi;
import es.pmdm.gymprofit.network.SesionApi;
import es.pmdm.gymprofit.ui.activities.CrearRutinaActivity;
import es.pmdm.gymprofit.ui.activities.EjerciciosActivity;
import es.pmdm.gymprofit.ui.activities.ProgramaDetalleActivity;
import es.pmdm.gymprofit.ui.activities.ProgramasActivity;
import es.pmdm.gymprofit.envivo.EmpezarSesion;
import es.pmdm.gymprofit.ui.widget.HojaMenu;
import es.pmdm.gymprofit.ui.widget.MenuRutina;
import es.pmdm.gymprofit.ui.widget.SeguirProgramaHoja;
import es.pmdm.gymprofit.ui.widget.TuProgramaVista;
import es.pmdm.gymprofit.utils.AvatarUtils;
import es.pmdm.gymprofit.utils.HoyToca;
import es.pmdm.gymprofit.utils.Transiciones;
import es.pmdm.gymprofit.utils.TuPrograma;
import es.pmdm.gymprofit.utils.UIHelper;
import es.pmdm.gymprofit.utils.UiFeedback;
import es.pmdm.gymprofit.utils.VistaEstado;

// ============================================================
// EntrenarFragment — pestaña Entrenar (GP-105, rehecha en GP-216, tablero 14).
//
// Arriba el buscador de ejercicios (abre la Biblioteca) y el avatar. Debajo:
//   · Tu programa (GP-074): sin programa, «Elige tu programa»; con él, su tarjeta con «día N de
//     M» y la tira del ciclo, el bloque «Hoy» con el botón de empezar y las rutinas del
//     programa con sus músculos y cuándo toca cada una. Lo pinta TuProgramaVista; el menú de la
//     tarjeta deja ver el programa, cambiar el tiempo, cambiar de programa o dejarlo.
//   · Mis rutinas: solo las propias; tocar abre el detalle, la pulsación larga el menú de siempre y
//     el botón, la sesión. Sin programa, la de Hoy toca lleva «Toca hoy».
//   · Por tu cuenta: entreno libre (registrar sesión sin rutina) y crear una rutina.
//   · Más programas: un carrusel con los demás programas de tu material; «Ver todos» abre la lista.
// El carrusel de plantillas se fue con la 1.2.0: desde entonces no hay predefinidas.
// ============================================================
public class EntrenarFragment extends BaseFragment {

    private final RutinaApi rutinaApi = ApiClient.service(RutinaApi.class);
    private final SesionApi sesionApi = ApiClient.service(SesionApi.class);
    private final ProgramaApi programaApi = ApiClient.service(ProgramaApi.class);

    private ActivityResultLauncher<Intent> recargar;
    private TuProgramaVista tuPrograma;
    // Las tarjetas de rutina entran una sola vez (GP-232).
    private final es.pmdm.gymprofit.ui.tarjetas.EntradaTarjeta entradaRutinas = new es.pmdm.gymprofit.ui.tarjetas.EntradaTarjeta();

    // Lo cargado: las rutinas activas (propias y del programa), las sesiones y el
    // programa que sigue. «Mis rutinas» se pinta con las tres; «Tu programa», con él.
    @Nullable private List<Rutina> propias;
    @Nullable private List<SesionEntrenamiento> sesiones;
    @Nullable private ProgramaQueSigue seguido;
    private boolean seguidoListo;
    private boolean falloPropias;
    /** «Tu programa» no cargó: su error ya dice el fallo de red y su «Reintentar» recarga también
     *  «Mis rutinas»; un segundo bloque igual debajo sobra (revisor, GP-064). */
    private boolean falloPrograma;
    private VistaEstado estadoMisRutinas;
    // Para que una respuesta de «Más programas» de una carga anterior no pise la actual.
    private int generacionProgramas;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        recargar = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                r -> { if (r.getResultCode() == Activity.RESULT_OK) cargarMisRutinas(); });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_entrenar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        findViewById(R.id.btnCrearRutina).setOnClickListener(v -> crearRutina());
        estadoMisRutinas = new VistaEstado(findViewById(R.id.estadoMisRutinas));
        findViewById(R.id.btnSinRutina).setOnClickListener(v -> empezar(null));
        findViewById(R.id.btnBuscarEjercicios).setOnClickListener(v -> abrirBiblioteca());
        findViewById(R.id.btnVerTodosProgramas).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProgramasActivity.class)));
        tuPrograma = new TuProgramaVista(findViewById(R.id.tuPrograma), accionesPrograma());

        // Los músculos de cada rutina salen del catálogo; si no llega, las filas salen sin ellos.
        CatalogoEjercicios.cargar(porId -> { if (isAdded() && porId != null) catalogoListo(porId); });

        // La rutina en curso dice «En curso» (GP-012): al empezar, guardar o descartar se repinta con
        // lo que ya hay, sin volver a pedirlo.
        SesionEnCursoRepositorio.get(requireContext()).getSesion().observe(getViewLifecycleOwner(), s -> {
            // Guardada: el programa avanza y cambia qué toca; se vuelve a pedir.
            boolean guardadaODescartada = habiaSesion && s == null;
            habiaSesion = s != null;
            if (guardadaODescartada) {
                cargarMisRutinas();
                return;
            }
            if (seguido != null) {
                tuPrograma.setRutinaEnCurso(rutinaEnCurso());
                tuPrograma.pintar(seguido);
            }
            listo();
        });
    }

    // Si en el último aviso había sesión en curso.
    private boolean habiaSesion;

    // La rutina de la sesión en curso, o null.
    @Nullable
    private Integer rutinaEnCurso() {
        SesionEnCurso s = SesionEnCursoRepositorio.get(requireContext()).actual();
        return s != null ? s.rutinaId : null;
    }

    @Override
    public void onResume() {
        super.onResume();
        // La sesión en curso, en el idioma de la app si cambió con ella abierta (GP-251).
        SesionEnCursoRepositorio.get(requireContext()).traducir();
        AvatarUtils.cabecera(requireContext(), findViewById(R.id.avatarCabecera), prefsManager);
        cargarMisRutinas();
    }

    private void catalogoListo(Map<Integer, Ejercicio> porId) {
        tuPrograma.setCatalogo(porId);
    }

    // ── Mis rutinas ─────────────────────────────────────────────────────────

    private void cargarMisRutinas() {
        int uid = prefsManager.getUsuarioId();
        propias = null;
        sesiones = null;
        seguido = null;
        seguidoListo = false;
        falloPropias = false;
        falloPrograma = false;
        findViewById(R.id.bloqueMisRutinas).setVisibility(View.VISIBLE);
        if (uid == -1) {
            // Sin id de cuenta: ni rutinas ni programa propios; la tarjeta lleva a Programas.
            propias = new ArrayList<>();
            sesiones = new ArrayList<>();
            seguidoListo = true;
            tuPrograma.sinPrograma();
            pintarMisRutinas();
            cargarMasProgramas(null);
            return;
        }
        cargarPrograma();
        // Carga en la sección la primera vez; al volver, las tarjetas se quedan hasta que llega lo nuevo.
        if (findViewById(R.id.cardMisRutinas).getVisibility() != View.VISIBLE) {
            estadoMisRutinas.cargando();
        }
        rutinaApi.getDeUsuarioActivas(uid).enqueue(new ApiCallback<List<Rutina>>() {
            @Override public void onOk(List<Rutina> l) {
                propias = l != null ? l : new ArrayList<>();
                // Las del programa son también rutinas activas: de aquí salen sus últimas veces (GP-232).
                if (isAdded()) tuPrograma.setUltimas(propias);
                listo();
            }
            @Override public void onFail(int code, String message) {
                if (!isAdded()) return;
                falloPropias = true;
                pintarErrorMisRutinas(code, message);
            }
        });
        sesionApi.getDeUsuario(uid).enqueue(new ApiCallback<List<SesionEntrenamiento>>() {
            @Override public void onOk(List<SesionEntrenamiento> l) { sesiones = l != null ? l : new ArrayList<>(); listo(); }
            @Override public void onFail(int code, String message) {
                // Las sesiones solo deciden cuál lleva «Toca hoy»: sin ellas se marcan
                // igual las rutinas, con la regla aplicada a «nunca hechas».
                sesiones = new ArrayList<>();
                listo();
            }
        });
    }

    // El programa que sigue: su tarjeta, y de él depende qué lleva «Toca hoy» abajo.
    private void cargarPrograma() {
        tuPrograma.cargando();
        programaApi.seguido().enqueue(new ApiCallback<ProgramaQueSigue>() {
            @Override public void onOk(ProgramaQueSigue s) {
                if (!isAdded()) return;
                seguido = s;
                seguidoListo = true;
                if (s == null) tuPrograma.sinPrograma();
                else {
                    tuPrograma.setRutinaEnCurso(rutinaEnCurso());
                    tuPrograma.pintar(s);
                }
                cargarMasProgramas(s);
                listo();
            }
            @Override public void onFail(int code, String message) {
                if (!isAdded()) return;
                // El fallo se enseña en la tarjeta, con reintentar; «Mis rutinas» se pinta
                // igual, sin marcar ninguna como la de hoy.
                seguidoListo = true;
                falloPrograma = true;
                if (falloPropias) findViewById(R.id.bloqueMisRutinas).setVisibility(View.GONE);
                tuPrograma.error(VistaEstado.mensaje(requireContext(), R.string.tu_programa_error, code, message),
                        () -> cargarMisRutinas());
                cargarMasProgramas(null);
                listo();
            }
        });
    }

    private void listo() {
        if (!isAdded() || falloPropias || propias == null || sesiones == null || !seguidoListo) return;
        pintarMisRutinas();
    }

    private void pintarMisRutinas() {
        LinearLayout lista = findViewById(R.id.listaMisRutinas);
        lista.removeAllViews();
        List<Rutina> mias = TuPrograma.misRutinas(propias);
        boolean vacia = mias.isEmpty();
        findViewById(R.id.cardMisRutinas).setVisibility(vacia ? View.GONE : View.VISIBLE);
        if (vacia) {
            // Sin acción: «Crear una rutina» está justo debajo, en «Por tu cuenta» (revisor).
            estadoMisRutinas.vacio(R.drawable.ic_ms_fitness_center, R.string.mis_rutinas_vacio);
            return;
        }
        estadoMisRutinas.oculto();

        // Siguiendo un programa, lo que toca está arriba: aquí no se marca ninguna.
        HoyToca.Eleccion hoy = HoyToca.elegir(seguido, propias, sesiones);
        int acento = ContextCompat.getColor(requireContext(), R.color.gp_cristal_acento);
        es.pmdm.gymprofit.ui.tarjetas.TextosTarjeta textos =
                es.pmdm.gymprofit.ui.tarjetas.TextosTarjeta.sobreCristal(requireContext());
        for (Rutina r : mias) {
            boolean toca = hoy != null && !hoy.delPrograma && hoy.rutina.getId() == r.getId();
            // La de la sesión en curso dice «En curso» y vuelve a ella (GP-012).
            Integer enCursoId = rutinaEnCurso();
            boolean enCurso = enCursoId != null && enCursoId == r.getId();

            // Una tarjeta por rutina (GP-232): zonas, pauta, la última vez con sus barras y ▶.
            es.pmdm.gymprofit.ui.tarjetas.TarjetaRutina.Datos d = new es.pmdm.gymprofit.ui.tarjetas.TarjetaRutina.Datos();
            d.id = r.getId();
            d.nombre = r.getNombre();
            d.zonas = textos.zonas(r.getMusculos());
            d.ejercicios = r.getNumEjercicios();
            d.minutos = r.getDuracionMinutos();
            d.ultimas = r.getUltimas();
            d.cuando = enCurso ? getString(R.string.envivo_en_curso) : toca ? getString(R.string.toca_hoy) : null;
            d.colorCuando = acento;
            d.empezarA11y = enCurso ? getString(R.string.envivo_volver_rutina_a11y, r.getNombre())
                    : getString(R.string.empezar_rutina_a11y, r.getNombre());
            // Sin ejercicios no hay nada que empezar: sin ▶, y tocarla abre la rutina para añadirlos
            // (GP-244, punto 10).
            boolean sinEjercicios = r.getNumEjercicios() == 0;
            View tarjeta = es.pmdm.gymprofit.ui.tarjetas.TarjetaRutina.pintar(lista, d, textos, entradaRutinas,
                    sinEjercicios ? null : () -> empezar(r));
            tarjeta.setOnClickListener(v -> {
                if (sinEjercicios) {
                    recargar.launch(es.pmdm.gymprofit.ui.activities.TuRutinaActivity.paraEditar(requireContext(), r.getId()));
                } else {
                    MenuRutina.abrirDetalle(requireActivity(), recargar, r, v);
                }
            });
            tarjeta.setOnLongClickListener(v -> {
                MenuRutina.mostrar(requireActivity(), v, r, recargar, this::cargarMisRutinas);
                return true;
            });
        }
    }

    // Sin la lista no se sabe si hay rutinas: el fallo, con «Reintentar», en el sitio de las tarjetas.
    private void pintarErrorMisRutinas(int code, String message) {
        ((LinearLayout) findViewById(R.id.listaMisRutinas)).removeAllViews();
        findViewById(R.id.cardMisRutinas).setVisibility(View.GONE);
        if (falloPrograma) {
            findViewById(R.id.bloqueMisRutinas).setVisibility(View.GONE);
            return;
        }
        estadoMisRutinas.error(VistaEstado.mensaje(requireContext(), R.string.mis_rutinas_error, code, message),
                this::cargarMisRutinas);
    }

    private void crearRutina() {
        recargar.launch(new Intent(requireContext(), CrearRutinaActivity.class));
    }

    // La sesión en vivo con esa rutina, o vacía si es null (GP-012). Con otra en curso,
    // EmpezarSesion pregunta.
    private void empezar(@Nullable Rutina r) {
        EmpezarSesion.empezar(requireActivity(), r);
    }

    // ── Tu programa ─────────────────────────────────────────────────────────

    private TuProgramaVista.Acciones accionesPrograma() {
        return new TuProgramaVista.Acciones() {
            @Override public void elegirPrograma() {
                startActivity(new Intent(requireContext(), ProgramasActivity.class));
            }
            @Override public void empezar(Rutina rutina) { EntrenarFragment.this.empezar(rutina); }
            @Override public void abrirRutina(Rutina rutina, View tarjeta) {
                MenuRutina.abrirDetalle(requireActivity(), recargar, rutina, tarjeta);
            }
            @Override public void menuRutina(View ancla, Rutina rutina) {
                MenuRutina.mostrar(requireActivity(), ancla, rutina, recargar, EntrenarFragment.this::cargarMisRutinas);
            }
            @Override public void menuPrograma(View ancla, ProgramaQueSigue s) { mostrarMenuPrograma(ancla, s); }
            @Override public void volverASeguir(ProgramaQueSigue s) { cambiarTiempo(s); }
            @Override public void dejar() { confirmarDejar(); }
        };
    }

    // Ver el programa, cambiar el tiempo, cambiar de programa y dejarlo.
    private void mostrarMenuPrograma(View ancla, ProgramaQueSigue s) {
        List<UIHelper.MenuAction> acciones = new ArrayList<>();
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_visibility, getString(R.string.tu_programa_ver), () ->
                startActivity(new Intent(requireContext(), ProgramaDetalleActivity.class)
                        .putExtra(ProgramaDetalleActivity.EXTRA_CODIGO, s.getPrograma().getCodigo()))));
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_schedule, getString(R.string.tu_programa_cambiar_tiempo),
                () -> cambiarTiempo(s)));
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_calendar_month, getString(R.string.tu_programa_cambiar),
                () -> startActivity(new Intent(requireContext(), ProgramasActivity.class))));
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_close, getString(R.string.tu_programa_dejar), true,
                this::confirmarDejar));
        HojaMenu.mostrar(requireActivity(), s.getPrograma().getNombre(), acciones);
    }

    private void cambiarTiempo(ProgramaQueSigue s) {
        SeguirProgramaHoja.mostrar(requireActivity(), s.getPrograma().getCodigo(), s.getPrograma().getNombre(), s,
                this::cargarMisRutinas);
    }

    private void confirmarDejar() {
        UIHelper.mostrarDialogoConIcono(requireActivity(), getString(R.string.tu_programa_dejar),
                getString(R.string.tu_programa_dejar_confirmar), R.drawable.ic_ms_close, () ->
                        programaApi.dejar().enqueue(new ApiCallback<Void>() {
                            @Override public void onOk(Void body) {
                                if (!isAdded()) return;
                                UIHelper.mostrarToastExito(requireActivity(), getString(R.string.tu_programa_dejado));
                                cargarMisRutinas();
                            }
                            @Override public void onFail(int code, String message) {
                                if (isAdded()) UiFeedback.toastError(requireActivity(), code, message);
                            }
                        }));
    }

    // ── Más programas ───────────────────────────────────────────────────────

    // Los demás programas del mismo material que el que sigue (o del que se eligió en Programas);
    // sin ellos el bloque no sale. Es un atajo a la lista, así que si falla no se avisa.
    private void cargarMasProgramas(@Nullable ProgramaQueSigue s) {
        final int esta = ++generacionProgramas;
        String equipamiento = s != null && s.getPrograma() != null && s.getPrograma().getEquipamiento() != null
                ? s.getPrograma().getEquipamiento() : prefsManager.getProgramasEquipamiento();
        final String codigoSeguido = s != null && s.getPrograma() != null ? s.getPrograma().getCodigo() : null;
        programaApi.listar(equipamiento).enqueue(new ApiCallback<List<Programa>>() {
            @Override public void onOk(List<Programa> lista) {
                if (!isAdded() || esta != generacionProgramas) return;
                pintarMasProgramas(lista, codigoSeguido);
            }
            @Override public void onFail(int code, String message) {
                // Se ignora a propósito: sin el carrusel, «Ver todos» y el menú del programa llevan a la lista.
                if (isAdded() && esta == generacionProgramas) findViewById(R.id.bloqueMasProgramas).setVisibility(View.GONE);
            }
        });
    }

    private void pintarMasProgramas(@Nullable List<Programa> lista, @Nullable String codigoSeguido) {
        LinearLayout carrusel = findViewById(R.id.listaMasProgramas);
        carrusel.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(carrusel.getContext());
        float dp = getResources().getDisplayMetrics().density;
        int n = 0;
        if (lista != null) {
            for (Programa p : lista) {
                if (p.getCodigo() != null && p.getCodigo().equals(codigoSeguido)) continue;
                View card = inflater.inflate(R.layout.item_programa_carrusel, carrusel, false);
                ((TextView) card.findViewById(R.id.tvProgramaNombre)).setText(p.getNombre());
                String material = TuProgramaVista.equipamiento(requireContext(), p.getEquipamiento());
                ((TextView) card.findViewById(R.id.tvProgramaMaterial)).setText(material);
                card.findViewById(R.id.franjaPrograma).setBackground(es.pmdm.gymprofit.ui.cristal.MaterialPrograma
                        .fondo(requireContext(), TuProgramaVista.colorDe(p.getEquipamiento()), R.dimen.radio_miniatura));
                String resumen = ProgramasActivity.diasYMinutos(requireContext(), p);
                ((TextView) card.findViewById(R.id.tvProgramaResumen)).setText(resumen);
                card.setContentDescription(getString(R.string.entrenar_programa_card_a11y, p.getNombre(),
                        material + ", " + resumen));
                card.setOnClickListener(v -> Transiciones.abrirTarjeta(requireActivity(), v,
                        new Intent(requireContext(), ProgramaDetalleActivity.class)
                                .putExtra(ProgramaDetalleActivity.EXTRA_CODIGO, p.getCodigo())));
                if (n > 0) ((LinearLayout.LayoutParams) card.getLayoutParams()).setMarginStart(Math.round(12 * dp));
                carrusel.addView(card);
                n++;
            }
        }
        findViewById(R.id.bloqueMasProgramas).setVisibility(n > 0 ? View.VISIBLE : View.GONE);
    }

    // ── Biblioteca ──────────────────────────────────────────────────────────

    // El buscador de arriba abre la Biblioteca con el teclado listo; los grupos se eligen con sus chips.
    private void abrirBiblioteca() {
        Intent i = new Intent(requireContext(), EjerciciosActivity.class);
        i.putExtra(EjerciciosActivity.EXTRA_BUSCAR, true);
        startActivity(i);
    }
}
