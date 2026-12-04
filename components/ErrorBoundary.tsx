import React from 'react';

interface ErrorBoundaryState {
    hasError: boolean;
    errorMessage: string;
}

class ErrorBoundary extends React.Component<{ children: React.ReactNode }, ErrorBoundaryState> {
    constructor(props: { children: React.ReactNode }) {
        super(props);
        this.state = { hasError: false, errorMessage: '' };
    }

    static getDerivedStateFromError(error: Error): ErrorBoundaryState {
        return {
            hasError: true,
            errorMessage: error.message || 'An unexpected application error occurred.'
        };
    }

    override componentDidCatch(error: Error, info: React.ErrorInfo): void {
        console.error('ErrorBoundary caught error:', error, info.componentStack);
    }

    override render(): React.ReactNode {
        if (this.state.hasError) {
            return (
                <div className="h-screen w-screen bg-[#020204] text-white flex items-center justify-center p-6">
                    <div className="max-w-lg w-full bg-[#09090e] border border-rage/50 rounded-lg p-6 space-y-4">
                        <h2 className="font-mythic text-lg text-rage">SYSTEM GUARD // SESSION RECOVERY</h2>
                        <p className="text-xs font-mono text-dim break-words bg-black/50 p-3 rounded border border-white/10">
                            {this.state.errorMessage}
                        </p>
                        <button
                            type="button"
                            onClick={() => this.setState({ hasError: false, errorMessage: '' })}
                            className="px-4 py-2 bg-gold text-black text-xs font-semibold rounded hover:bg-gold/90"
                        >
                            Reset View &amp; Continue
                        </button>
                    </div>
                </div>
            );
        }
        return this.props.children;
    }
}

export default ErrorBoundary;
