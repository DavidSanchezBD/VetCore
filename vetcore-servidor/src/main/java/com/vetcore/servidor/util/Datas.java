package com.vetcore.servidor.util;

import java.text.DateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Manipulacao de datas (aula 14) com a API java.time:
 * LocalDate, LocalDateTime, Period, DateTimeFormatter (formatos e Locale).
 *
 * Regras da agenda da clinica:
 *  - segunda a sexta das 08:00 as 18:00, sabado das 08:00 as 12:00, domingo fechado;
 *  - consultas de 30 minutos (horarios cheios ou meia hora);
 *  - nao se agenda no passado.
 */
public final class Datas
{   public static final int DURACAO_CONSULTA_MIN = 30;
    public static final DateTimeFormatter ISO_DATA = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter ISO_DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    public static final DateTimeFormatter LOG = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter BR_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Datas() { }

    // ----------------------------------------------------------- conversao
    public static LocalDate data(String iso)
    {   if (iso == null || iso.isBlank())
            return null;
        try
        {   return LocalDate.parse(iso.trim().substring(0, Math.min(10, iso.trim().length())), ISO_DATA);
        }
        catch (DateTimeParseException e)
        {   throw new IllegalArgumentException("erro.data.invalida");
        }
    }

    public static LocalDateTime dataHora(String iso)
    {   if (iso == null || iso.isBlank())
            return null;
        try
        {   String s = iso.trim();
            if (s.length() > 16)
                s = s.substring(0, 16);         // descarta segundos
            return LocalDateTime.parse(s, ISO_DATA_HORA);
        }
        catch (DateTimeParseException e)
        {   throw new IllegalArgumentException("erro.data.invalida");
        }
    }

    public static String iso(LocalDate d)           { return d == null ? null : d.format(ISO_DATA); }
    public static String iso(LocalDateTime d)       { return d == null ? null : d.format(ISO_DATA_HORA); }

    /** Data/hora por extenso no idioma escolhido (FormatStyle + Locale, como no slide). */
    public static String porExtenso(LocalDateTime d, Locale l)
    {   if (d == null)
            return "-";
        return d.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(l));
    }

    /** Data por extenso no idioma escolhido (LocalDate + Locale). */
    public static String dataPorExtenso(LocalDate d, Locale l)
    {   if (d == null)
            return "-";
        return d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(l));
    }

    /** Formatacao com DateFormat + Locale (aula 14) para interoperabilidade com java.util.Date. */
    public static String formatarComDateFormat(LocalDateTime d, Locale l)
    {   if (d == null)
            return "-";
        Date data = Date.from(d.atZone(ZoneId.systemDefault()).toInstant());
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, l).format(data);
    }

    // ----------------------------------------------------------- idade
    /** Idade em anos e meses (Period.between). */
    public static int[] idade(LocalDate nascimento, LocalDate hoje)
    {   if (nascimento == null)
            return null;
        Period p = Period.between(nascimento, hoje);
        return new int[] { p.getYears(), p.getMonths() };
    }

    /** Dias que faltam para o proximo aniversario (0 = hoje). */
    public static long diasAteAniversario(LocalDate nascimento, LocalDate hoje)
    {   LocalDate prox = nascimento.withYear(hoje.getYear());
        if (nascimento.getMonthValue() == 2 && nascimento.getDayOfMonth() == 29 && !hoje.isLeapYear())
            prox = LocalDate.of(hoje.getYear(), 2, 28);
        if (prox.isBefore(hoje))
            prox = prox.plusYears(1);
        return java.time.temporal.ChronoUnit.DAYS.between(hoje, prox);
    }

    // ----------------------------------------------------------- agenda
    public static LocalTime abertura(DayOfWeek dia)
    {   return dia == DayOfWeek.SUNDAY ? null : LocalTime.of(8, 0);
    }

    public static LocalTime fechamento(DayOfWeek dia)
    {   if (dia == DayOfWeek.SUNDAY)
            return null;
        return dia == DayOfWeek.SATURDAY ? LocalTime.of(12, 0) : LocalTime.of(18, 0);
    }

    /**
     * Valida um horario de consulta. Devolve null se estiver ok, ou a chave do erro.
     */
    public static String problemaNoHorario(LocalDateTime quando, LocalDateTime agora)
    {   if (quando == null)
            return "erro.data.invalida";
        if (quando.isBefore(agora))
            return "erro.agenda.passado";
        DayOfWeek dia = quando.getDayOfWeek();
        if (dia == DayOfWeek.SUNDAY)
            return "erro.agenda.domingo";
        LocalTime hora = quando.toLocalTime();
        if (hora.getMinute() % DURACAO_CONSULTA_MIN != 0 || hora.getSecond() != 0)
            return "erro.agenda.intervalo";
        if (hora.isBefore(abertura(dia)) || !hora.plusMinutes(DURACAO_CONSULTA_MIN).isAfter(hora)
            || hora.plusMinutes(DURACAO_CONSULTA_MIN).isAfter(fechamento(dia)))
            return "erro.agenda.foraExpediente";
        if (quando.isAfter(agora.plusYears(1)))
            return "erro.agenda.longe";
        return null;
    }

    /** Todos os horarios de atendimento de um dia (08:00, 08:30, ...). */
    public static List<LocalDateTime> horariosDoDia(LocalDate dia)
    {   List<LocalDateTime> lista = new ArrayList<>();
        LocalTime ini = abertura(dia.getDayOfWeek());
        LocalTime fim = fechamento(dia.getDayOfWeek());
        if (ini == null)
            return lista;
        for (LocalTime t = ini; !t.plusMinutes(DURACAO_CONSULTA_MIN).isAfter(fim); t = t.plusMinutes(DURACAO_CONSULTA_MIN))
            lista.add(dia.atTime(t));
        return lista;
    }
}
