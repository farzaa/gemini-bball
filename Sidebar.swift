import SwiftUI
import AVFoundation

// MARK: - Theme Colors
extension Color {
    // Helper function to convert HSL to RGB
    static func hsl(_ h: Double, _ s: Double, _ l: Double, _ a: Double = 1.0) -> Color {
        let c = (1 - abs(2 * l - 1)) * s
        let x = c * (1 - abs((h / 60).truncatingRemainder(dividingBy: 2) - 1))
        let m = l - c / 2
        
        var r: Double = 0, g: Double = 0, b: Double = 0
        
        if h < 60 {
            r = c; g = x; b = 0
        } else if h < 120 {
            r = x; g = c; b = 0
        } else if h < 180 {
            r = 0; g = c; b = x
        } else if h < 240 {
            r = 0; g = x; b = c
        } else if h < 300 {
            r = x; g = 0; b = c
        } else {
            r = c; g = 0; b = x
        }
        
        return Color(red: r + m, green: g + m, blue: b + m, opacity: a)
    }
    
    // Theme Colors - Light Mode
    struct Theme {
        // Background colors - Very dark blue/black like the login screen
        static let background = Color.hsl(220, 0.20, 0.08) // Very dark blue/black
        static let foreground = Color.hsl(0, 0, 1.00) // #ffffff
        
        // Card colors
        static let card = Color.hsl(0, 0, 1.00)
        static let cardForeground = Color.hsl(0, 0, 0.039)
        
        // Popover colors
        static let popover = Color.hsl(0, 0, 1.00)
        static let popoverForeground = Color.hsl(0, 0, 0.039)
        
        // Primary colors - Bright teal/cyan from login screen
        static let primary = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let primaryForeground = Color.hsl(0, 0, 1.00) // #ffffff
        
        // Secondary colors
        static let secondary = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let secondaryForeground = Color.hsl(0, 0, 1.00)
        
        // Muted colors
        static let muted = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let mutedForeground = Color.hsl(180, 0.80, 0.60, 0.6)
        
        // Accent colors
        static let accent = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let accentForeground = Color.hsl(0, 0, 1.00)
        
        // Destructive colors
        static let destructive = Color.hsl(0, 0.842, 0.602)
        static let destructiveForeground = Color.hsl(0, 0, 0.98)
        
        // Border and input colors
        static let border = Color.hsl(0, 0, 0.898)
        static let input = Color.hsl(0, 0, 0.898)
        static let ring = Color.hsl(0, 0, 0.039)
        
        // Chart colors
        static let chart1 = Color.hsl(12, 0.76, 0.61)
        static let chart2 = Color.hsl(173, 0.58, 0.39)
        static let chart3 = Color.hsl(197, 0.37, 0.24)
        static let chart4 = Color.hsl(43, 0.74, 0.66)
        static let chart5 = Color.hsl(27, 0.87, 0.67)
        
        // Sidebar colors - Light Mode
        static let sidebarBackground = Color.hsl(0, 0, 0.98)
        static let sidebarForeground = Color.hsl(240, 0.053, 0.261)
        static let sidebarPrimary = Color.hsl(240, 0.059, 0.10)
        static let sidebarPrimaryForeground = Color.hsl(0, 0, 0.98)
        static let sidebarAccent = Color.hsl(240, 0.048, 0.959)
        static let sidebarAccentForeground = Color.hsl(240, 0.059, 0.10)
        static let sidebarBorder = Color.hsl(220, 0.13, 0.91)
        static let sidebarRing = Color.hsl(217.2, 0.912, 0.598)
    }
    
    // Dark Theme Colors
    struct DarkTheme {
        // Background colors - Very dark blue/black like the login screen
        static let background = Color.hsl(220, 0.20, 0.08) // Very dark blue/black
        static let foreground = Color.hsl(0, 0, 1.00) // #ffffff
        
        // Card colors
        static let card = Color.hsl(0, 0, 0.039)
        static let cardForeground = Color.hsl(0, 0, 0.98)
        
        // Popover colors
        static let popover = Color.hsl(0, 0, 0.039)
        static let popoverForeground = Color.hsl(0, 0, 0.98)
        
        // Primary colors - Bright teal/cyan from login screen
        static let primary = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let primaryForeground = Color.hsl(0, 0, 1.00) // #ffffff
        
        // Secondary colors
        static let secondary = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let secondaryForeground = Color.hsl(0, 0, 1.00)
        
        // Muted colors
        static let muted = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let mutedForeground = Color.hsl(180, 0.80, 0.60, 0.6)
        
        // Accent colors
        static let accent = Color.hsl(180, 0.80, 0.60) // Bright teal/cyan
        static let accentForeground = Color.hsl(0, 0, 1.00)
        
        // Destructive colors
        static let destructive = Color.hsl(0, 0.628, 0.306)
        static let destructiveForeground = Color.hsl(0, 0, 0.98)
        
        // Border and input colors
        static let border = Color.hsl(0, 0, 0.149)
        static let input = Color.hsl(0, 0, 0.149)
        static let ring = Color.hsl(0, 0, 0.831)
        
        // Chart colors
        static let chart1 = Color.hsl(220, 0.70, 0.50)
        static let chart2 = Color.hsl(160, 0.60, 0.45)
        static let chart3 = Color.hsl(30, 0.80, 0.55)
        static let chart4 = Color.hsl(280, 0.65, 0.60)
        static let chart5 = Color.hsl(340, 0.75, 0.55)
        
        // Sidebar colors - Dark Mode
        static let sidebarBackground = Color.hsl(240, 0.059, 0.10)
        static let sidebarForeground = Color.hsl(240, 0.048, 0.959)
        static let sidebarPrimary = Color.hsl(224.3, 0.763, 0.48)
        static let sidebarPrimaryForeground = Color.hsl(0, 0, 1.00)
        static let sidebarAccent = Color.hsl(240, 0.037, 0.159)
        static let sidebarAccentForeground = Color.hsl(240, 0.048, 0.959)
        static let sidebarBorder = Color.hsl(240, 0.037, 0.159)
        static let sidebarRing = Color.hsl(217.2, 0.912, 0.598)
    }
    
    // Helper to get theme-aware colors
    static func themed(_ lightColor: Color, _ darkColor: Color, for colorScheme: ColorScheme) -> Color {
        return colorScheme == .dark ? darkColor : lightColor
    }
}

// MARK: - Theme-aware Color Extension
extension Color {
    static func appBackground(for colorScheme: ColorScheme) -> Color {
        themed(Theme.background, DarkTheme.background, for: colorScheme)
    }
    
    static func appForeground(for colorScheme: ColorScheme) -> Color {
        themed(Theme.foreground, DarkTheme.foreground, for: colorScheme)
    }
    
    static func appPrimary(for colorScheme: ColorScheme) -> Color {
        themed(Theme.primary, DarkTheme.primary, for: colorScheme)
    }
    
    static func appSecondary(for colorScheme: ColorScheme) -> Color {
        themed(Theme.secondary, DarkTheme.secondary, for: colorScheme)
    }
    
    static func appAccent(for colorScheme: ColorScheme) -> Color {
        themed(Theme.accent, DarkTheme.accent, for: colorScheme)
    }
    
    static func appSidebarBackground(for colorScheme: ColorScheme) -> Color {
        themed(Theme.sidebarBackground, DarkTheme.sidebarBackground, for: colorScheme)
    }
    
    static func appSidebarForeground(for colorScheme: ColorScheme) -> Color {
        themed(Theme.sidebarForeground, DarkTheme.sidebarForeground, for: colorScheme)
    }
}

// MARK: - Sport Model
struct Sport: Identifiable, Hashable, CustomStringConvertible {
    let id = UUID()
    let name: String
    let icon: String
    
    var description: String { "\(icon) \(name)" }
    
    static let sports = [
        Sport(name: "Soccer", icon: "⚽"),
        Sport(name: "Basketball", icon: "🏀"),
        Sport(name: "Tennis", icon: "🎾"),
        Sport(name: "Baseball", icon: "⚾"),
        Sport(name: "Football", icon: "🏈"),
        Sport(name: "Volleyball", icon: "🏐"),
        Sport(name: "Cricket", icon: "🏏")
    ]
}


// MARK: - Camera View Component
struct CameraView: UIViewControllerRepresentable {
    let selectedSport: String
    @Binding var isPresented: Bool
    
    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.delegate = context.coordinator
        picker.sourceType = .camera
        picker.cameraDevice = .rear
        picker.cameraFlashMode = .auto
        picker.mediaTypes = ["public.movie", "public.image"] // Enable both video and image
        picker.videoQuality = .typeHigh
        picker.videoMaximumDuration = 60 // 60 seconds max
        print("UIImagePickerController created with camera")
        return picker
    }
    
    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}
    
    func makeCoordinator() -> Coordinator {
        Coordinator(self)
    }
    
    class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let parent: CameraView
        
        init(_ parent: CameraView) {
            self.parent = parent
        }
        
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey : Any]) {
            // Handle the captured image/video here
            if let videoURL = info[.mediaURL] as? URL {
                print("Captured video for sport: \(parent.selectedSport) at: \(videoURL)")
                // Save video to photo library
                UISaveVideoAtPathToSavedPhotosAlbum(videoURL.path, nil, nil, nil)
            } else if let image = info[.originalImage] as? UIImage {
                print("Captured image for sport: \(parent.selectedSport)")
                // Save image to photo library
                UIImageWriteToSavedPhotosAlbum(image, nil, nil, nil)
            }
            parent.isPresented = false
        }
        
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            parent.isPresented = false
        }
    }
}

// MARK: - Custom Dropdown Component
struct CustomDropdown<T: Identifiable & Hashable>: View where T: CustomStringConvertible {
    let title: String
    let options: [T]
    @Binding var selectedValue: T?
    let placeholder: String
    let isDisabled: Bool
    let onSelection: (() -> Void)?
    @Environment(\.colorScheme) var colorScheme
    
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption)
                .fontWeight(.medium)
                .foregroundColor(.appForeground(for: colorScheme).opacity(0.7))
            
            Menu {
                ForEach(options) { option in
                    Button(action: {
                        selectedValue = option
                        onSelection?() // Trigger camera immediately
                    }) {
                        HStack {
                            Text(option.description)
                            if selectedValue?.id == option.id {
                                Spacer()
                                Image(systemName: "checkmark")
                                    .foregroundColor(.appPrimary(for: colorScheme))
                            }
                        }
                    }
                }
            } label: {
                HStack {
                    Text(selectedValue?.description ?? placeholder)
                        .foregroundColor(selectedValue == nil ? .appForeground(for: colorScheme).opacity(0.6) : .appForeground(for: colorScheme))
                    Spacer()
                    Image(systemName: "chevron.down")
                        .foregroundColor(.appForeground(for: colorScheme).opacity(0.6))
                        .font(.caption)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(Color.appBackground(for: colorScheme).opacity(0.5))
                .cornerRadius(8)
            }
            .disabled(isDisabled)
        }
    }
}

// MARK: - Chat Sidebar Component
struct ChatSidebar: View {
    @Binding var selectedSport: String?
    @Binding var showSidebar: Bool
    @Binding var showCamera: Bool
    @Environment(\.colorScheme) var colorScheme
    
    var body: some View {
        VStack(spacing: 0) {
            // Header with close button
            VStack(spacing: 16) {
                HStack {
                    // Close button
                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.3)) {
                            showSidebar = false
                        }
                    }) {
                        Image(systemName: "sidebar.left")
                            .font(.title2)
                            .foregroundColor(.white)
                    }
                    
                    Spacer()
                }
                
                HStack(spacing: 8) {
                    // Simple logo icon - force cyan color
                    Image(systemName: "sportscourt")
                        .font(.title2)
                        .foregroundColor(.cyan) // Direct cyan color
                    
                    Text("CoachVision")
                        .font(.headline)
                        .fontWeight(.semibold)
                        .foregroundColor(.white) // Direct white color
                }
                
                VStack(spacing: 16) {
                    // Sport Selection
                    CustomDropdown(
                        title: "Sport",
                        options: Sport.sports,
                        selectedValue: Binding(
                            get: { Sport.sports.first { $0.name == selectedSport } },
                            set: { newValue in
                                selectedSport = newValue?.name
                            }
                        ),
                        placeholder: "Select a sport",
                        isDisabled: false,
                        onSelection: {
                            print("Sport selected: \(selectedSport ?? "nil")")
                            if selectedSport != nil {
                                print("Opening camera...")
                                showCamera = true
                            }
                        }
                    )
                }
            }
            .padding()
            
            Spacer()
        }
        .background(Color.appBackground(for: colorScheme))
        .overlay(
            Rectangle()
                .frame(width: 1)
                .foregroundColor(Color.appBackground(for: colorScheme).opacity(0.3)),
            alignment: .trailing
        )
    }
}

// MARK: - Main Content View
struct MainContentView: View {
    @Binding var selectedSport: String?
    @Environment(\.colorScheme) var colorScheme
    
    var body: some View {
        VStack(spacing: 20) {
            Text("CoachVision")
                .font(.largeTitle)
                .fontWeight(.bold)
                .foregroundColor(.white) // Direct white color
                .shadow(color: .black.opacity(0.5), radius: 3, x: 0, y: 3)
            
            if let sport = selectedSport {
                Text("Selected: \(sport)")
                    .font(.title2)
                    .foregroundColor(.cyan) // Direct cyan color
                    .shadow(color: .black.opacity(0.5), radius: 3, x: 0, y: 3)
            } else {
                Text("Select a sport to start")
                    .foregroundColor(.white.opacity(0.8)) // Direct white with opacity
                    .shadow(color: .black.opacity(0.5), radius: 3, x: 0, y: 3)
            }
            
            Spacer()
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// MARK: - Main App View
struct SportSidebarApp: View {
    @State private var selectedSport: String?
    @State private var showSidebar = true
    @State private var showCamera = false
    @Environment(\.colorScheme) var colorScheme
    
    var body: some View {
        ZStack {
            // Solid background matching the theme
            Color.appBackground(for: colorScheme)
                .ignoresSafeArea()
            
            // Centered image with seamless blending
            if let uiImage = UIImage(named: "Coach_Vision_1.webp") {
                Image(uiImage: uiImage)
                    .resizable()
                    .aspectRatio(contentMode: .fit)
                    .frame(maxWidth: 300, maxHeight: 300)
                    .clipShape(RoundedRectangle(cornerRadius: 20))
                    .overlay(
                        RoundedRectangle(cornerRadius: 20)
                            .fill(Color.appBackground(for: colorScheme).opacity(0.3)) // Lighter overlay to show image
                    )
                    .background(
                        RoundedRectangle(cornerRadius: 20)
                            .fill(Color.appBackground(for: colorScheme))
                    )
                    .shadow(color: .black.opacity(0.2), radius: 5, x: 0, y: 2)
            } else {
                // Fallback: Show a placeholder if image not found
                RoundedRectangle(cornerRadius: 20)
                    .fill(Color.appBackground(for: colorScheme))
                    .frame(width: 300, height: 300)
                    .overlay(
                        VStack {
                            Image(systemName: "photo")
                                .font(.largeTitle)
                                .foregroundColor(.white.opacity(0.5))
                            Text("Image not found")
                                .foregroundColor(.white.opacity(0.5))
                                .font(.caption)
                        }
                    )
                    .shadow(color: .black.opacity(0.2), radius: 5, x: 0, y: 2)
            }
            
            // Main app content - always full screen
            MainContentView(
                selectedSport: $selectedSport
            )
            
            // Sidebar toggle button - only show when sidebar is closed
            if !showSidebar {
                VStack {
                    HStack {
                        Button(action: {
                            withAnimation(.easeInOut(duration: 0.3)) {
                                showSidebar = true
                            }
                        }) {
                            Image(systemName: "sidebar.left")
                                .font(.title)
                                .foregroundColor(.white)
                        }
                        .padding(.top, 60)
                        .padding(.leading, 20)
                        
                        Spacer()
                    }
                    Spacer()
                }
            }
            
            // Sidebar overlay - slides over content without moving it
            if showSidebar {
                HStack {
                    ChatSidebar(
                        selectedSport: $selectedSport,
                        showSidebar: $showSidebar,
                        showCamera: $showCamera
                    )
                    .frame(width: 280)
                    .background(Color.appBackground(for: colorScheme))
                    .transition(.move(edge: .leading))
                    
                    Spacer()
                }
            }
        }
        .animation(.easeInOut(duration: 0.3), value: showSidebar)
        .sheet(isPresented: $showCamera) {
            CameraView(selectedSport: selectedSport ?? "Unknown", isPresented: $showCamera)
        }
        .preferredColorScheme(.dark) // Force dark mode to showcase the theme
    }
}

// MARK: - App Entry Point
@main
struct SportSidebarAppMain: App {
    init() {
        print("SportSidebarAppMain launched!")
    }
    var body: some Scene {
        WindowGroup {
            SportSidebarApp()
        }
    }
}

// MARK: - Preview
struct SportSidebarApp_Previews: PreviewProvider {
    static var previews: some View {
        SportSidebarApp()
    }
}

