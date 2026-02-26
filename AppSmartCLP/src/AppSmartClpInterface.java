import javax.swing.*;
import javax.swing.border.TitledBorder;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.util.HashMap;
import java.util.Map;

public class AppSmartClpInterface extends JFrame {
    private JTabbedPane tabbedPane;
    private JTextArea logArea;
    private JButton connectButton, disconnectButton, readButton, writeButton;
    private JLabel statusLabel;
    
    // Cores claras para o novo tema
    private Color bgWhite = new Color(245, 245, 245);
    private Color bgLightBlue = new Color(173, 216, 230); // Azul claro
    private Color bgDarkerBlue = new Color(135, 206, 250); // Azul um pouco mais escuro para botões
    private Color textDark = new Color(50, 50, 50);
    private Color accentBlue = new Color(30, 144, 255); // Azul dodger para destaque
    
    // IPs dos setores
    private final String IP_ESTOQUE = "10.74.241.10";
    private final String IP_PROCESSO = "10.74.241.20";
    private final String IP_MONTAGEM = "10.74.241.30";
    private final String IP_EXPEDICAO = "10.74.241.40";
    
    // Componentes específicos de cada aba
    private JTextField[] ipFields = new JTextField[4];
    private JTextField[] dbFields = new JTextField[4];
    private JTextField[] startFields = new JTextField[4];
    private JTextField[] tipoFields = new JTextField[4];
    private JTextField[] valorFields = new JTextField[4];
    private JPanel[] meterPanels = new JPanel[4];
    private String[] setorNomes = {"ESTOQUE", "PROCESSO", "MONTAGEM", "EXPEDIÇÃO"};
    
    // Cache para valores lidos (otimização)
    private Map<String, Object> valorCache = new HashMap<>();
    
    public AppSmartClpInterface() {
        setTitle("APP SMART CLP - Interface de Comunicação S7");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(bgWhite);
        
        // Painel superior com título
        JPanel topPanel = new JPanel();
        topPanel.setBackground(bgLightBlue);
        topPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JLabel titleLabel = new JLabel("APP SMART CLP");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(textDark);
        topPanel.add(titleLabel);
        
        add(topPanel, BorderLayout.NORTH);
        
        // Criando o TabbedPane
        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(bgWhite);
        tabbedPane.setForeground(textDark);
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        
        // Adicionando as abas
        tabbedPane.addTab("ESTOQUE", criarAbaSetor(0));
        tabbedPane.addTab("PROCESSO", criarAbaSetor(1));
        tabbedPane.addTab("MONTAGEM", criarAbaSetor(2));
        tabbedPane.addTab("EXPEDIÇÃO", criarAbaSetor(3));
        
        // Listener para quando mudar de aba
        tabbedPane.addChangeListener(new ChangeListener() {
            public void stateChanged(ChangeEvent e) {
                int index = tabbedPane.getSelectedIndex();
                log("Aba selecionada: " + setorNomes[index]);
            }
        });
        
        add(tabbedPane, BorderLayout.CENTER);
        
        // Painel inferior com botões e log
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(bgLightBlue);
        
        // Painel de botões principais (mais visíveis)
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(bgLightBlue);
        
        connectButton = createMainButton("CONECTAR", accentBlue);
        disconnectButton = createMainButton("DESCONECTAR", new Color(220, 20, 60)); // Vermelho
        readButton = createMainButton("LEITURA", new Color(50, 150, 50)); // Verde
        writeButton = createMainButton("ESCRITA", new Color(255, 140, 0)); // Laranja
        
        buttonPanel.add(connectButton);
        buttonPanel.add(disconnectButton);
        buttonPanel.add(readButton);
        buttonPanel.add(writeButton);
        
        southPanel.add(buttonPanel, BorderLayout.NORTH);
        
        // Área de log
        logArea = new JTextArea(6, 50);
        logArea.setEditable(false);
        logArea.setBackground(Color.WHITE);
        logArea.setForeground(textDark);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(accentBlue),
            "LOG DE OPERAÇÕES - 500ms",
            TitledBorder.DEFAULT_JUSTIFICATION,
            TitledBorder.DEFAULT_POSITION,
            new Font("Arial", Font.BOLD, 12),
            accentBlue
        ));
        southPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Status
        statusLabel = new JLabel(" Desconectado ");
        statusLabel.setForeground(new Color(220, 20, 60));
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        southPanel.add(statusLabel, BorderLayout.SOUTH);
        
        add(southPanel, BorderLayout.SOUTH);
        
        // Ações dos botões
        connectButton.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> disconnect());
        readButton.addActionListener(e -> read());
        writeButton.addActionListener(e -> write());
        
        setSize(850, 700);
        setLocationRelativeTo(null);
        
        // Timer para limpar cache periodicamente
        new Timer(5000, e -> valorCache.clear()).start();
    }
    
    private JPanel criarAbaSetor(int index) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(bgWhite);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // IP (não editável)
        gbc.gridx = 0; gbc.gridy = 0;
        JLabel ipLabel = new JLabel("IP:");
        ipLabel.setForeground(textDark);
        ipLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(ipLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 2;
        ipFields[index] = new JTextField(20);
        ipFields[index].setText(getIpPorIndex(index));
        ipFields[index].setBackground(bgLightBlue);
        ipFields[index].setForeground(textDark);
        ipFields[index].setCaretColor(textDark);
        ipFields[index].setEditable(false);
        ipFields[index].setFont(new Font("Monospaced", Font.BOLD, 14));
        panel.add(ipFields[index], gbc);
        
        // DB
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        JLabel dbLabel = new JLabel("DB:");
        dbLabel.setForeground(textDark);
        dbLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(dbLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 2;
        dbFields[index] = new JTextField(20);
        dbFields[index].setText("1");
        dbFields[index].setBackground(Color.WHITE);
        dbFields[index].setForeground(textDark);
        dbFields[index].setCaretColor(textDark);
        dbFields[index].setFont(new Font("Monospaced", Font.PLAIN, 14));
        panel.add(dbFields[index], gbc);
        
        // START
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1;
        JLabel startLabel = new JLabel("START:");
        startLabel.setForeground(textDark);
        startLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(startLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        startFields[index] = new JTextField(20);
        startFields[index].setText("0");
        startFields[index].setBackground(Color.WHITE);
        startFields[index].setForeground(textDark);
        startFields[index].setCaretColor(textDark);
        startFields[index].setFont(new Font("Monospaced", Font.PLAIN, 14));
        panel.add(startFields[index], gbc);
        
        // TIPO
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 1;
        JLabel tipoLabel = new JLabel("TIPO:");
        tipoLabel.setForeground(textDark);
        tipoLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(tipoLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 3; gbc.gridwidth = 2;
        tipoFields[index] = new JTextField(20);
        tipoFields[index].setText("1-Bit, 2-Byte, 3-Int, 4-Float, 5-String");
        tipoFields[index].setBackground(bgLightBlue);
        tipoFields[index].setForeground(textDark);
        tipoFields[index].setCaretColor(textDark);
        tipoFields[index].setEditable(false);
        tipoFields[index].setFont(new Font("Arial", Font.PLAIN, 12));
        panel.add(tipoFields[index], gbc);
        
        // Valor para escrita
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 1;
        JLabel valorLabel = new JLabel("VALOR:");
        valorLabel.setForeground(textDark);
        valorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(valorLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 4; gbc.gridwidth = 2;
        valorFields[index] = new JTextField(20);
        valorFields[index].setBackground(Color.WHITE);
        valorFields[index].setForeground(textDark);
        valorFields[index].setCaretColor(textDark);
        valorFields[index].setFont(new Font("Monospaced", Font.PLAIN, 14));
        panel.add(valorFields[index], gbc);
        
        // Medidor visual (sem valores)
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 3;
        meterPanels[index] = criarMeterPanel(index);
        meterPanels[index].setPreferredSize(new Dimension(400, 40));
        meterPanels[index].setBackground(bgWhite);
        panel.add(meterPanels[index], gbc);
        
        return panel;
    }
    
    private JPanel criarMeterPanel(int index) {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Fundo
                g2d.setColor(bgLightBlue);
                g2d.fillRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 10, 10);
                
                // Níveis diferentes para cada setor
                int nivel = switch(index) {
                    case 0 -> 85; // Estoque
                    case 1 -> 60; // Processo
                    case 2 -> 45; // Montagem
                    case 3 -> 30; // Expedição
                    default -> 50;
                };
            }
        };
    }
    
    private JButton createMainButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.WHITE, 2),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Efeito hover
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.brighter());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
    
    private String getIpPorIndex(int index) {
        return switch(index) {
            case 0 -> IP_ESTOQUE;
            case 1 -> IP_PROCESSO;
            case 2 -> IP_MONTAGEM;
            case 3 -> IP_EXPEDICAO;
            default -> "";
        };
    }
    
    private int getAbaSelecionada() {
        return tabbedPane.getSelectedIndex();
    }
    
    private void connect() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        String ip = ipFields[aba].getText();
        
        log("Conectando ao CLP do setor " + setor + " (" + ip + ")...");
        
        // Simulação de conexão rápida (500ms)
        Timer timer = new Timer(500, e -> {
            statusLabel.setText(" Conectado - " + setor);
            statusLabel.setForeground(new Color(50, 150, 50));
            log("Conectado com sucesso ao " + setor);
        });
        timer.setRepeats(false);
        timer.start();
    }
    
    private void disconnect() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        
        log("Desconectando do setor " + setor + "...");
        
        Timer timer = new Timer(500, e -> {
            statusLabel.setText(" Desconectado ");
            statusLabel.setForeground(new Color(220, 20, 60));
            log("Desconectado.");
        });
        timer.setRepeats(false);
        timer.start();
    }
    
    private void read() {
        try {
            int aba = getAbaSelecionada();
            String setor = setorNomes[aba];
            String ip = ipFields[aba].getText();
            int db = Integer.parseInt(dbFields[aba].getText());
            int start = Integer.parseInt(startFields[aba].getText());
            
            String[] tipos = {"Bit", "Byte", "Int", "Float", "String"};
            int tipo = JOptionPane.showOptionDialog(this,
                "Selecione o tipo de leitura para " + setor + ":",
                "Tipo de Leitura",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                tipos,
                tipos[0]);
            
            if (tipo >= 0) {
                String key = setor + "_" + db + "_" + start + "_" + tipo;
                
                log("Lendo " + setor + " (" + ip + ") - DB" + db + " - Offset: " + start + " - Tipo: " + tipos[tipo]);
                
                // Simulação de leitura em 500ms
                Timer timer = new Timer(500, e -> {
                    // Verifica cache primeiro
                    String valorLido;
                    if (valorCache.containsKey(key)) {
                        valorLido = (String) valorCache.get(key);
                        log("(CACHE) Valor lido: " + valorLido);
                    } else {
                        valorLido = switch (aba) {
                            case 0 -> switch (tipo) {
                                case 0 -> "false";
                                case 1 -> "85";
                                case 2 -> "500";
                                case 3 -> "85.5";
                                case 4 -> "Nível: 85%";
                                default -> "?";
                            };
                            case 1 -> switch (tipo) {
                                case 0 -> "true";
                                case 1 -> "60";
                                case 2 -> "350";
                                case 3 -> "60.2";
                                case 4 -> "Temperatura: 60°C";
                                default -> "?";
                            };
                            case 2 -> switch (tipo) {
                                case 0 -> "true";
                                case 1 -> "45";
                                case 2 -> "200";
                                case 3 -> "45.8";
                                case 4 -> "Peças: 200";
                                default -> "?";
                            };
                            case 3 -> switch (tipo) {
                                case 0 -> "false";
                                case 1 -> "30";
                                case 2 -> "150";
                                case 3 -> "30.1";
                                case 4 -> "Caixas: 150";
                                default -> "?";
                            };
                            default -> "?";
                        };
                        
                        valorCache.put(key, valorLido);
                        log("Valor lido: " + valorLido);
                    }
                    
                    JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                        "Valor lido: " + valorLido, 
                        "Resultado da Leitura - " + setor, 
                        JOptionPane.INFORMATION_MESSAGE);
                });
                timer.setRepeats(false);
                timer.start();
            }
        } catch (NumberFormatException ex) {
            log("Erro: Valores inválidos!");
            JOptionPane.showMessageDialog(this, 
                "DB e START devem ser números válidos!", 
                "Erro de Validação", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void write() {
        try {
            int aba = getAbaSelecionada();
            String setor = setorNomes[aba];
            String ip = ipFields[aba].getText();
            int db = Integer.parseInt(dbFields[aba].getText());
            int start = Integer.parseInt(startFields[aba].getText());
            String valor = valorFields[aba].getText();
            
            if (valor.isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "Digite um valor no campo VALOR da aba " + setor, 
                    "Aviso", 
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            log("Escrevendo no " + setor + " (" + ip + ") - DB" + db + " - Offset: " + start + " - Valor: " + valor);
            
            // Simulação de escrita 
            Timer timer = new Timer(500, e -> {
                log("Escrita realizada com sucesso no " + setor);
                
                // Limpa cache relacionado a este setor
                valorCache.entrySet().removeIf(entry -> entry.getKey().startsWith(setor));
                
                // Atualiza o medidor visual
                meterPanels[aba].repaint();
                
                JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                    "Escrita realizada com sucesso!", 
                    "Sucesso - " + setor, 
                    JOptionPane.INFORMATION_MESSAGE);
            });
            timer.setRepeats(false);
            timer.start();
            
        } catch (NumberFormatException ex) {
            log("Erro: DB e START devem ser números!");
            JOptionPane.showMessageDialog(this, 
                "DB e START devem ser números válidos!", 
                "Erro de Validação", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + new java.util.Date().toString().substring(11, 19) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new AppSmartClpInterface().setVisible(true);
        });
    }
}