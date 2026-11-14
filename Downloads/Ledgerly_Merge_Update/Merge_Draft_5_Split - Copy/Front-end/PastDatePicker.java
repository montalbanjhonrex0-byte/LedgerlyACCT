import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/** Three dropdowns (Month, Day, Year). Future dates cannot be chosen at all. */
class PastDatePicker extends JPanel {
    static final String[] MONTHS={"January","February","March","April","May","June","July","August","September","October","November","December"};
    final JComboBox<String> month=new JComboBox<>();
    final JComboBox<Integer> day=new JComboBox<>();
    final JComboBox<Integer> year=new JComboBox<>();
    private final LocalDate today=LocalDate.now();
    private boolean busy=false;

    PastDatePicker() {
        super(new GridLayout(1,3,8,0));
        setBackground(Color.WHITE);
        for(int y=today.getYear();y>=today.getYear()-20;y--) year.addItem(y);
        year.setSelectedItem(today.getYear());
        refreshMonths(today.getMonthValue()-1);
        refreshDays(today.getDayOfMonth());
        year.addActionListener(e -> { if(busy) return; refreshMonths(month.getSelectedIndex()); refreshDays(selectedDay()); });
        month.addActionListener(e -> { if(busy) return; refreshDays(selectedDay()); });
        add(month); add(day); add(year);
    }
    private int selectedYear() { return year.getSelectedItem()==null?today.getYear():(Integer)year.getSelectedItem(); }
    private int selectedDay() { return day.getSelectedItem()==null?1:(Integer)day.getSelectedItem(); }

    /** This year: only months up to the current month. */
    private void refreshMonths(int keepIndex) {
        busy=true;
        int max=selectedYear()==today.getYear()?today.getMonthValue():12;
        month.removeAllItems();
        for(int i=0;i<max;i++) month.addItem(MONTHS[i]);
        month.setSelectedIndex(Math.max(0,Math.min(keepIndex,max-1)));
        busy=false;
    }
    /** This month: only days up to today. */
    private void refreshDays(int keepDay) {
        busy=true;
        int y=selectedYear(), m=month.getSelectedIndex()+1;
        int max=java.time.YearMonth.of(y,m).lengthOfMonth();
        if(y==today.getYear() && m==today.getMonthValue()) max=Math.min(max,today.getDayOfMonth());
        day.removeAllItems();
        for(int d=1;d<=max;d++) day.addItem(d);
        day.setSelectedItem(Math.min(keepDay,max));
        busy=false;
    }
    /** The chosen date. It is never after today. */
    LocalDate getDate() {
        LocalDate d=LocalDate.of(selectedYear(),month.getSelectedIndex()+1,selectedDay());
        return d.isAfter(today)?today:d;
    }
}
