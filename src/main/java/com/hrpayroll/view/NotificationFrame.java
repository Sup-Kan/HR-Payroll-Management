package com.hrpayroll.view;

import com.hrpayroll.dao.NotificationDAO;
import com.hrpayroll.model.DatabaseEnvironment;
import com.hrpayroll.util.Session;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.List;

/** Soạn, gửi, nhận và tra cứu thư nội bộ trong môi trường dữ liệu đang hoạt động. */
public class NotificationFrame extends JFrame {
    private final JTextField senderField=new JTextField();
    private final JTextField recipientSearch=new JTextField();
    private final JComboBox<NotificationDAO.Recipient> recipientCombo=new JComboBox<>();
    private final JTextField subjectField=new JTextField();
    private final JTextArea bodyArea=new JTextArea(5,30);

    private final DefaultTableModel inboxModel=createModel();
    private final DefaultTableModel sentModel=createModel();
    private final JTable inboxTable=new JTable(inboxModel);
    private final JTable sentTable=new JTable(sentModel);
    private List<Object[]> inboxRows=java.util.Collections.emptyList();
    private List<Object[]> sentRows=java.util.Collections.emptyList();
    private final JTextArea messageView=new JTextArea();
    private final JLabel detailHint=new JLabel("Chọn một thư để xem nội dung.",SwingConstants.CENTER);
    private boolean senderAvailable;
    private final CardLayout detailCards=new CardLayout();
    private final JPanel detailPanel=new JPanel(detailCards);

    private static DefaultTableModel createModel() {
        return new DefaultTableModel(new Object[]{"Mã","Người gửi","Email","Tiêu đề","Thời gian","Trạng thái"},0) {
            @Override public boolean isCellEditable(int r,int c){return false;}
        };
    }

    public NotificationFrame() {
        setTitle("Hộp thư nội bộ");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1100,720); setMinimumSize(new Dimension(850,580)); setLocationRelativeTo(null);
        JPanel root=new JPanel(new BorderLayout(12,12));
        root.setBorder(new EmptyBorder(14,16,14,16)); setContentPane(root);
        UITheme.applyWhenReady(this);

        JPanel compose=new JPanel(new GridBagLayout());
        compose.setBorder(BorderFactory.createTitledBorder("Soạn thư mới"));
        senderField.setEditable(false);
        recipientCombo.addItem(null);
        recipientCombo.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
                super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value==null)setText("Chưa chọn người nhận"); return this;
            }
        });
        bodyArea.setLineWrap(true); bodyArea.setWrapStyleWord(true);
        addRow(compose,0,"Người gửi:",senderField);
        addRecipientSearchRow(compose,1);
        addRow(compose,2,"Người nhận:",recipientCombo);
        addRow(compose,3,"Tiêu đề:",subjectField);
        GridBagConstraints c=new GridBagConstraints();
        c.gridx=0;c.gridy=4;c.anchor=GridBagConstraints.NORTHWEST;c.insets=new Insets(5,6,5,8);
        compose.add(new JLabel("Nội dung:"),c);
        c=new GridBagConstraints();c.gridx=1;c.gridy=4;c.weightx=1;c.weighty=1;c.fill=GridBagConstraints.BOTH;c.insets=new Insets(5,6,5,6);
        compose.add(new JScrollPane(bodyArea),c);

        JButton sendButton=new JButton("Gửi thư");
        JButton clearButton=new JButton("Làm mới");
        JButton refreshButton=new JButton("Làm mới hộp thư");
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));
        actions.add(clearButton);actions.add(sendButton);
        JPanel top=new JPanel(new BorderLayout(0,8));top.add(compose,BorderLayout.CENTER);top.add(actions,BorderLayout.SOUTH);
        root.add(top,BorderLayout.NORTH);

        configureTable(inboxTable); configureTable(sentTable);
        JScrollPane inboxScroll=new JScrollPane(inboxTable);
        inboxScroll.setBorder(BorderFactory.createTitledBorder("Thư đã nhận"));
        JScrollPane sentScroll=new JScrollPane(sentTable);
        sentScroll.setBorder(BorderFactory.createTitledBorder("Thư đã gửi"));
        JTabbedPane mailTabs=new JTabbedPane();
        mailTabs.addTab("Hộp thư đến",inboxScroll);
        mailTabs.addTab("Đã gửi",sentScroll);

        messageView.setEditable(false);messageView.setLineWrap(true);messageView.setWrapStyleWord(true);
        messageView.setBorder(new EmptyBorder(8,8,8,8));
        detailPanel.setBorder(BorderFactory.createTitledBorder("Nội dung chi tiết"));
        detailHint.setForeground(UIManager.getColor("Label.disabledForeground"));
        JPanel empty=new JPanel(new BorderLayout());empty.add(detailHint,BorderLayout.CENTER);
        detailPanel.add(empty,"EMPTY");
        detailPanel.add(new JScrollPane(messageView),"MESSAGE");
        JPanel listArea=new JPanel(new BorderLayout(0,6));
        listArea.add(mailTabs,BorderLayout.CENTER);
        listArea.add(refreshButton,BorderLayout.SOUTH);
        JSplitPane lower=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,listArea,detailPanel);
        lower.setResizeWeight(0.56);lower.setContinuousLayout(true);lower.setOneTouchExpandable(true);lower.setBorder(null);
        root.add(lower,BorderLayout.CENTER);

        sendButton.addActionListener(e->send());
        clearButton.addActionListener(e->clearCompose());
        refreshButton.addActionListener(e->refreshAll());
        inboxTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())showSelected(inboxTable,inboxRows,true);});
        sentTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())showSelected(sentTable,sentRows,false);});

        try {
            senderField.setText(NotificationDAO.currentSenderEmail());senderAvailable=true;
            senderField.setToolTipText("Email nhân viên liên kết với tài khoản đang đăng nhập.");
        } catch(SQLException ex) {
            senderField.setText("Không có email liên kết");senderField.setToolTipText(ex.getMessage());senderAvailable=false;
        }
        refreshAll();
    }

    private void configureTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);table.setFillsViewportHeight(true);
    }

    private void addRecipientSearchRow(JPanel panel,int row) {
        GridBagConstraints label=new GridBagConstraints();label.gridx=0;label.gridy=row;label.anchor=GridBagConstraints.WEST;label.insets=new Insets(4,6,4,8);
        panel.add(new JLabel("Tìm người nhận (họ tên / SĐT):"),label);
        JPanel searchPanel=new JPanel(new BorderLayout(8,0));searchPanel.add(recipientSearch,BorderLayout.CENTER);
        JButton searchButton=new JButton("Tìm người nhận");searchPanel.add(searchButton,BorderLayout.EAST);
        GridBagConstraints field=new GridBagConstraints();field.gridx=1;field.gridy=row;field.weightx=1;field.fill=GridBagConstraints.HORIZONTAL;field.insets=new Insets(4,6,4,6);
        panel.add(searchPanel,field);searchButton.addActionListener(e->searchRecipients());
    }

    private void addRow(JPanel panel,int row,String label,JComponent field) {
        GridBagConstraints a=new GridBagConstraints();a.gridx=0;a.gridy=row;a.anchor=GridBagConstraints.WEST;a.insets=new Insets(4,6,4,8);
        panel.add(new JLabel(label),a);
        GridBagConstraints b=new GridBagConstraints();b.gridx=1;b.gridy=row;b.weightx=1;b.fill=GridBagConstraints.HORIZONTAL;b.insets=new Insets(4,6,4,6);
        panel.add(field,b);
    }

    private void searchRecipients() {
        String keyword=recipientSearch.getText().trim();
        if(keyword.isEmpty()){JOptionPane.showMessageDialog(this,"Nhập họ tên hoặc số điện thoại trước khi tìm kiếm.");return;}
        try {
            recipientCombo.removeAllItems();recipientCombo.addItem(null);
            List<NotificationDAO.Recipient> found=NotificationDAO.searchRecipients(keyword);
            for(NotificationDAO.Recipient r:found)recipientCombo.addItem(r);
            recipientCombo.setSelectedIndex(0);
            if(found.isEmpty())JOptionPane.showMessageDialog(this,"Không tìm thấy nhân viên phù hợp.");
            else recipientCombo.showPopup();
        } catch(SQLException ex){error(ex);}
    }

    private void send() {
        if(!senderAvailable){JOptionPane.showMessageDialog(this,"Tài khoản chưa liên kết nhân viên có email.","Thiếu người gửi",JOptionPane.WARNING_MESSAGE);return;}
        NotificationDAO.Recipient recipient=(NotificationDAO.Recipient)recipientCombo.getSelectedItem();
        String subject=subjectField.getText().trim(),body=bodyArea.getText().trim();
        if(recipient==null){JOptionPane.showMessageDialog(this,"Vui lòng tìm kiếm và chọn người nhận.");return;}
        if(subject.isEmpty()||body.isEmpty()){JOptionPane.showMessageDialog(this,"Vui lòng nhập tiêu đề và nội dung.");return;}
        try {
            NotificationDAO.send(recipient.id,subject,body);
            JOptionPane.showMessageDialog(this,
                "Đã lưu thư vào môi trường "+Session.getDatabaseEnvironment().getLabel()+".\nNgười nhận: "+recipient.name+"\nNgười nhận có thể xem trong mục Hộp thư đến khi đăng nhập PRIMARY.",
                "Gửi thư thành công",JOptionPane.INFORMATION_MESSAGE);
            clearCompose();refreshAll();
        } catch(SQLException ex) {
            JOptionPane.showMessageDialog(this,
                "Không xác nhận được việc gửi thư. Không nên coi thư là đã gửi thành công.\n"+ex.getMessage(),
                "Gửi thư chưa hoàn tất",JOptionPane.ERROR_MESSAGE);
            refreshAll();
        }
    }

    private void clearCompose() {
        recipientSearch.setText("");recipientCombo.removeAllItems();recipientCombo.addItem(null);
        subjectField.setText("");bodyArea.setText("");
    }

    private void refreshAll() {
        try {
            inboxRows=NotificationDAO.inbox();sentRows=NotificationDAO.sent();
            fillModel(inboxModel,inboxRows);fillModel(sentModel,sentRows);
            detailCards.show(detailPanel,"EMPTY");
            detailHint.setText(inboxRows.isEmpty()?"Chưa có thư trong hộp thư đến.":"Chọn một thư để xem nội dung.");
        } catch(SQLException ex){error(ex);}
    }

    private void fillModel(DefaultTableModel model,List<Object[]> rows) {
        model.setRowCount(0);SimpleDateFormat fmt=new SimpleDateFormat("dd/MM/yyyy HH:mm");
        for(Object[] row:rows)model.addRow(new Object[]{row[0],row[1],row[2],row[3],fmt.format(row[4]),row[5]});
    }

    private void showSelected(JTable table,List<Object[]> rows,boolean inbox) {
        int viewRow=table.getSelectedRow();
        if(viewRow<0){detailCards.show(detailPanel,"EMPTY");return;}
        int modelRow=table.convertRowIndexToModel(viewRow);
        if(modelRow<0||modelRow>=rows.size())return;
        Object[] row=rows.get(modelRow);
        String when=new SimpleDateFormat("dd/MM/yyyy HH:mm").format(row[4]);
        DatabaseEnvironment env=(DatabaseEnvironment)row[9];
        messageView.setText("Người gửi: "+row[1]+"\nEmail người gửi: "+row[2]
            +"\nNgười nhận: "+row[7]+"\nEmail người nhận: "+row[8]
            +"\nTiêu đề: "+row[3]+"\nThời gian: "+when+"\nMôi trường lưu: "+env.getLabel()
            +"\nTrạng thái: "+row[5]+"\n\n"+row[6]);
        detailCards.show(detailPanel,"MESSAGE");messageView.setCaretPosition(0);
        if(inbox&&!"Đã đọc".equals(row[5])) {
            try {
                NotificationDAO.markRead(((Number)row[0]).longValue(),env);
                row[5]="Đã đọc";table.setValueAt("Đã đọc",modelRow,5);
            } catch(SQLException ex){error(ex);}
        }
        detailPanel.revalidate();detailPanel.repaint();
    }

    private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Lỗi thông báo",JOptionPane.ERROR_MESSAGE);}
}
